package me.desht.modularrouters.network;

import me.desht.modularrouters.ModularRouters;
import me.desht.modularrouters.block.tile.ModularRouterBlockEntity;
import me.desht.modularrouters.container.handler.BaseModuleHandler.ModuleFilterHandler;
import me.desht.modularrouters.item.module.ModuleItem;
import me.desht.modularrouters.item.smartfilter.SmartFilterItem;
import me.desht.modularrouters.logic.ModuleTarget;
import me.desht.modularrouters.logic.filter.Filter;
import me.desht.modularrouters.util.MFLocator;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import me.desht.modularrouters.porting.capabilities.LazyOptional;
import me.desht.modularrouters.porting.items.IItemHandler;
import me.desht.modularrouters.porting.network.NetworkEvent;
import me.desht.modularrouters.porting.network.PacketDistributor;

import java.util.function.Supplier;

/**
 * Received on: SERVER
 *
 * Sent when a filter's settings have been changed in any way via its GUI.
 * The filter could be in a player's hand, or in a module (which may or may not be in a router...)
 */
public class FilterSettingsMessage {
    private static final double MAX_TARGET_DISTANCE_SQR = 64.0;

    private final Operation op;
    private final CompoundTag payload;
    private final MFLocator locator;

    public enum Operation {
        CLEAR_ALL, REMOVE_ITEM, MERGE, LOAD, ADD_STRING, REMOVE_AT, ANY_ALL_FLAG
    }

    public FilterSettingsMessage(Operation op, MFLocator locator, CompoundTag payload) {
        this.op = op;
        this.locator = locator;
        this.payload = payload;
    }

    public FilterSettingsMessage(FriendlyByteBuf buf) {
        int ordinal = buf.readVarInt();
        Operation[] operations = Operation.values();
        op = ordinal >= 0 && ordinal < operations.length ? operations[ordinal] : null;
        locator = MFLocator.fromBuffer(buf);
        payload = buf.readNbt();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeEnum(op);
        locator.writeBuf(buf);
        buf.writeNbt(payload);
    }

    public Operation getOp() {
        return op;
    }

    public CompoundTag getPayload() {
        return payload;
    }

    public LazyOptional<IItemHandler> getTargetInventory() {
        if (payload == null) {
            return LazyOptional.empty();
        }
        try {
            ModuleTarget target = ModuleTarget.fromNBT(payload);
            return target.getItemHandler();
        } catch (RuntimeException e) {
            return LazyOptional.empty();
        }
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player != null) {
                processPacket(player);
            }
        });
        ctx.get().setPacketHandled(true);
    }

    private void processPacket(ServerPlayer player) {
        if (!validate(player)) {
            ModularRouters.LOGGER.warn("rejecting invalid filter settings packet from {}", player.getGameProfile().getName());
            return;
        }

        ItemStack moduleStack = locator.getModuleStack(player);
        ItemStack filterStack = locator.getTargetItem(player);
        if (filterStack.getItem() instanceof SmartFilterItem sf) {
            GuiSyncMessage response = sf.onReceiveSettingsMessage(player, this, filterStack, moduleStack);
            if (!moduleStack.isEmpty()) {
                ModularRouterBlockEntity router = locator.getRouter(player.level()).orElse(null);
                ModuleFilterHandler filterHandler = new ModuleFilterHandler(moduleStack, router);
                filterHandler.setStackInSlot(locator.filterSlot, filterStack);
                filterHandler.save();
                if (locator.hand != null) {
                    player.setItemInHand(locator.hand, filterHandler.getHolderStack());
                } else if (router != null) {
                    router.recompileNeeded(ModularRouterBlockEntity.COMPILE_MODULES);
                }
            }
            if (response != null) {
                PacketDistributor.TargetPoint tp = new PacketDistributor.TargetPoint(player.getX(), player.getY(), player.getZ(),
                        8, player.getCommandSenderWorld().dimension());
                PacketHandler.NETWORK.send(PacketDistributor.NEAR.with(() -> tp), response);
            }
        }
    }

    private boolean validate(ServerPlayer player) {
        if (op == null || payload == null) {
            return false;
        }
        if (locator.routerPos != null && !player.level().isLoaded(locator.routerPos)) {
            return false;
        }
        if (!validatePayloadShape(player)) {
            return false;
        }

        ItemStack filterStack = locator.getTargetItem(player);
        if (!(filterStack.getItem() instanceof SmartFilterItem)) {
            return false;
        }

        if (locator.routerPos != null) {
            Level level = player.level();
            if (!level.isLoaded(locator.routerPos)) {
                return false;
            }
            ModularRouterBlockEntity router = locator.getRouter(level).orElse(null);
            if (router == null || !router.canPlayerAccess(player)) {
                return false;
            }
            if (locator.routerSlot < 0 || locator.routerSlot >= router.getModules().getSlots()) {
                return false;
            }
            if (!(locator.getModuleStack(player).getItem() instanceof ModuleItem)) {
                return false;
            }
            return locator.filterSlot >= 0 && locator.filterSlot < Filter.FILTER_SIZE;
        }

        if (locator.hand != null) {
            ItemStack handStack = player.getItemInHand(locator.hand);
            if (locator.filterSlot >= 0) {
                return handStack.getItem() instanceof ModuleItem && locator.filterSlot < Filter.FILTER_SIZE;
            }
            return handStack.getItem() instanceof SmartFilterItem;
        }

        return false;
    }

    private boolean validatePayloadShape(ServerPlayer player) {
        return switch (op) {
            case CLEAR_ALL -> true;
            case REMOVE_ITEM -> true;
            case ADD_STRING -> hasBoundedString("Tag") || hasBoundedString("ModId")
                    || hasBoundedString("String") || hasBoundedString("Comparison");
            case REMOVE_AT -> payload.contains("Pos", Tag.TAG_INT);
            case ANY_ALL_FLAG -> payload.contains("MatchAll", Tag.TAG_BYTE);
            case MERGE, LOAD -> validateBulkTarget(player);
        };
    }

    private boolean hasBoundedString(String key) {
        return payload.contains(key, Tag.TAG_STRING) && payload.getString(key).length() <= 256;
    }

    private boolean validateBulkTarget(ServerPlayer player) {
        if (!payload.contains("Pos", Tag.TAG_COMPOUND) || !payload.contains("Face", Tag.TAG_BYTE)) {
            return false;
        }
        int faceOrdinal = payload.getByte("Face");
        if (faceOrdinal < 0 || faceOrdinal >= 6) {
            return false;
        }

        ModuleTarget target;
        try {
            target = ModuleTarget.fromNBT(payload);
        } catch (RuntimeException e) {
            return false;
        }
        Level level = player.level();
        return target.isSameWorld(level)
                && level.isLoaded(target.gPos.pos())
                && player.distanceToSqr(Vec3.atCenterOf(target.gPos.pos())) <= MAX_TARGET_DISTANCE_SQR
                && target.getItemHandler().isPresent();
    }
}
