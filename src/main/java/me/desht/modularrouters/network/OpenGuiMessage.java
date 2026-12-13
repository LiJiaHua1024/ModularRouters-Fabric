package me.desht.modularrouters.network;

import me.desht.modularrouters.ModularRouters;
import me.desht.modularrouters.block.tile.ModularRouterBlockEntity;
import me.desht.modularrouters.item.module.ModuleItem;
import me.desht.modularrouters.item.smartfilter.SmartFilterItem;
import me.desht.modularrouters.logic.filter.Filter;
import me.desht.modularrouters.util.MFLocator;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import me.desht.modularrouters.porting.network.NetworkEvent;
import me.desht.modularrouters.porting.network.NetworkHooks;

import java.util.Optional;
import java.util.function.Supplier;

/**
 * Received on: SERVER
 *
 * Sent when the client needs the server to open (or reopen) a container-based GUI.
 * 1) Reopen router GUI when installed module has been edited
 * 2) Reopen module GUI when installed filter has been edited
 * 3) Open installed module GUI
 * 4) Open installed filter GUI (only if it is container-based)
 */
public class OpenGuiMessage {
    private enum Operation {
        ROUTER,
        MODULE_HELD,
        MODULE_INSTALLED,
        FILTER_HELD,
        FILTER_INSTALLED
    }

    private final Operation operation;
    private final MFLocator locator;

    private OpenGuiMessage(Operation operation, MFLocator locator) {
        this.operation = operation;
        this.locator = locator;
    }

    OpenGuiMessage(FriendlyByteBuf buf) {
        int ordinal = buf.readVarInt();
        Operation[] operations = Operation.values();
        operation = ordinal >= 0 && ordinal < operations.length ? operations[ordinal] : null;
        locator = MFLocator.fromBuffer(buf);
    }

    public static OpenGuiMessage openRouter(MFLocator locator) {
        return new OpenGuiMessage(Operation.ROUTER, locator);
    }

    public static OpenGuiMessage openModuleInHand(MFLocator locator) {
        return new OpenGuiMessage(Operation.MODULE_HELD, locator);
    }

    public static OpenGuiMessage openModuleInRouter(MFLocator locator) {
        return new OpenGuiMessage(Operation.MODULE_INSTALLED, locator);
    }

    public static OpenGuiMessage openFilterInHeldModule(MFLocator locator) {
        return new OpenGuiMessage(Operation.FILTER_HELD, locator);
    }

    public static OpenGuiMessage openFilterInInstalledModule(MFLocator locator) {
        return new OpenGuiMessage(Operation.FILTER_INSTALLED, locator);
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeEnum(operation);
        locator.writeBuf(buf);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null || operation == null) {
                return;
            }

            switch (operation) {
                case ROUTER -> {
                    // item router GUI
                    if (validateRouterAccess(player, true)) {
                        locator.getRouter(player.getCommandSenderWorld())
                                .ifPresent(router -> NetworkHooks.openScreen(player, router, locator.routerPos));
                    }
                }
                case MODULE_HELD -> {
                    // module held in player's hand
                    if (locator.hand != null && locator.getModuleStack(player).getItem() instanceof ModuleItem) {
                        NetworkHooks.openScreen(player, new ModuleItem.ModuleMenuProvider(player, locator), locator::writeBuf);
                    } else {
                        warn(player, "held module validation failed");
                    }
                }
                case MODULE_INSTALLED -> {
                    // module installed in a router
                    if (validateRouterAccess(player, true) && locator.getModuleStack(player).getItem() instanceof ModuleItem) {
                        NetworkHooks.openScreen(player, new ModuleItem.ModuleMenuProvider(player, locator), locator::writeBuf);
                    } else {
                        warn(player, "installed module validation failed");
                    }
                }
                case FILTER_HELD -> {
                    // filter is held directly, or is in a module in player's hand
                    if (validateHeldFilter(player)) {
                        NetworkHooks.openScreen(player, new SmartFilterItem.FilterMenuProvider(player, locator), locator::writeBuf);
                    } else {
                        warn(player, "held filter validation failed");
                    }
                }
                case FILTER_INSTALLED -> {
                    // filter is in a module in a router
                    if (validateInstalledFilter(player)) {
                        NetworkHooks.openScreen(player, new SmartFilterItem.FilterMenuProvider(player, locator), locator::writeBuf);
                    } else {
                        warn(player, "installed filter validation failed");
                    }
                }
            }
        });
        ctx.get().setPacketHandled(true);
    }

    private boolean validateRouterAccess(ServerPlayer player, boolean requireModuleSlot) {
        if (locator.routerPos == null || !player.getCommandSenderWorld().isLoaded(locator.routerPos)) {
            warn(player, "router position missing or unloaded");
            return false;
        }
        Optional<ModularRouterBlockEntity> routerOpt = locator.getRouter(player.getCommandSenderWorld());
        if (routerOpt.isEmpty()) {
            warn(player, "router not found");
            return false;
        }
        ModularRouterBlockEntity router = routerOpt.get();
        if (!router.canPlayerAccess(player)) {
            warn(player, "router access denied");
            return false;
        }
        if (requireModuleSlot && (locator.routerSlot < 0 || locator.routerSlot >= router.getModules().getSlots())) {
            warn(player, "module slot out of range");
            return false;
        }
        return true;
    }

    private boolean validateHeldFilter(ServerPlayer player) {
        if (locator.hand == null) {
            return false;
        }
        ItemStack target = locator.getTargetItem(player);
        if (!(target.getItem() instanceof SmartFilterItem filter) || !filter.hasMenu()) {
            return false;
        }
        ItemStack handStack = player.getItemInHand(locator.hand);
        if (handStack.getItem() instanceof SmartFilterItem) {
            return true;
        }
        return handStack.getItem() instanceof ModuleItem
                && locator.filterSlot >= 0 && locator.filterSlot < Filter.FILTER_SIZE;
    }

    private boolean validateInstalledFilter(ServerPlayer player) {
        if (!validateRouterAccess(player, true)) {
            return false;
        }
        if (!(locator.getModuleStack(player).getItem() instanceof ModuleItem)) {
            return false;
        }
        if (locator.filterSlot < 0 || locator.filterSlot >= Filter.FILTER_SIZE) {
            return false;
        }
        ItemStack target = locator.getTargetItem(player);
        return target.getItem() instanceof SmartFilterItem filter && filter.hasMenu();
    }

    private void warn(ServerPlayer player, String reason) {
        ModularRouters.LOGGER.warn("ignoring OpenGuiMessage for {} - {}", player.getGameProfile().getName(), reason);
    }
}
