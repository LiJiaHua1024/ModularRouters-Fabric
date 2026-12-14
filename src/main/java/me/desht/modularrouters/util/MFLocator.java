package me.desht.modularrouters.util;

import me.desht.modularrouters.block.tile.ModularRouterBlockEntity;
import me.desht.modularrouters.container.handler.BaseModuleHandler;
import me.desht.modularrouters.core.ModBlockEntities;
import me.desht.modularrouters.item.module.ModuleItem;
import me.desht.modularrouters.item.smartfilter.SmartFilterItem;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.apache.commons.lang3.Validate;

import javax.annotation.Nonnull;
import java.util.Objects;
import java.util.Optional;

/**
 * Unified object to locate a module or filter.
 */
@SuppressWarnings("ClassCanBeRecord")
public class MFLocator {
    public enum ItemType { MODULE, FILTER }
    public final InteractionHand hand;   // hand the player is holding the module/filter
    public final BlockPos routerPos;  // router the module is installed in
    public final int routerSlot;  // router slot that the module is in
    public final int filterSlot;  // module slot that the filter is in
    private final ItemType itemType;
    private final boolean formatValid;

    private MFLocator(ItemType itemType, InteractionHand hand, BlockPos routerPos, int routerSlot, int filterSlot) {
        this(itemType, hand, routerPos, routerSlot, filterSlot, true);
        Validate.isTrue(hand != null || routerPos != null && routerSlot >= 0);
    }

    private MFLocator(ItemType itemType, InteractionHand hand, BlockPos routerPos, int routerSlot, int filterSlot, boolean formatValid) {
        this.itemType = itemType;
        this.hand = hand;
        this.routerPos = routerPos;
        this.routerSlot = routerSlot;
        this.filterSlot = filterSlot;
        this.formatValid = formatValid;
    }

    public static MFLocator heldModule(InteractionHand hand) {
        return new MFLocator(ItemType.MODULE, hand, null, -1, -1);
    }

    public static MFLocator heldFilter(InteractionHand hand) {
        return new MFLocator(ItemType.FILTER, hand, null, -1, -1);
    }

    public static MFLocator moduleInRouter(BlockPos routerPos, int routerSlot) {
        return new MFLocator(ItemType.MODULE, null, routerPos, routerSlot, -1);
    }

    public static MFLocator filterInHeldModule(InteractionHand hand, int filterSlot) {
        return new MFLocator(ItemType.FILTER, hand, null, -1, filterSlot);
    }

    public static MFLocator filterInInstalledModule(BlockPos routerPos, int routerSlot, int filterSlot) {
        return new MFLocator(ItemType.FILTER, null, routerPos, routerSlot, filterSlot);
    }

    public static MFLocator fromBuffer(FriendlyByteBuf buf) {
        ItemType type = readEnumSafely(buf, ItemType.class);
        InteractionHand hand = null;
        BlockPos routerPos = null;
        int routerSlot  = -1;
        if (buf.readBoolean()) {
            routerPos = buf.readBlockPos();
            routerSlot = buf.readByte();
        } else {
            hand = readEnumSafely(buf, InteractionHand.class);
        }
        int filterSlot = buf.readByte();
        boolean structurallyValid = hand != null || routerPos != null && routerSlot >= 0;
        boolean formatValid = type != null && structurallyValid
                && (routerPos != null || hand != null)
                && filterSlot >= -1;
        return new MFLocator(type, hand, routerPos, routerSlot, filterSlot, formatValid);
    }

    private static <E extends Enum<E>> E readEnumSafely(FriendlyByteBuf buf, Class<E> enumClass) {
        int ordinal = buf.readVarInt();
        E[] values = enumClass.getEnumConstants();
        return ordinal >= 0 && ordinal < values.length ? values[ordinal] : null;
    }

    public boolean isFormatValid() {
        return formatValid;
    }

    public void writeBuf(FriendlyByteBuf buf) {
        if (!formatValid) {
            throw new IllegalStateException("cannot serialize invalid locator");
        }
        buf.writeEnum(itemType);
        buf.writeBoolean(routerPos != null);
        if (routerPos != null) {
            buf.writeBlockPos(routerPos);
            buf.writeByte(routerSlot);
        } else {
            buf.writeEnum(hand);
        }
        buf.writeByte(filterSlot);
    }

    @Nonnull
    public ItemStack getTargetItem(Player player) {
        if (!formatValid) return ItemStack.EMPTY;
        if (itemType == ItemType.MODULE) {
            if (hand != null) {
                return player.getItemInHand(hand).getItem() instanceof ModuleItem ? player.getItemInHand(hand) : ItemStack.EMPTY;
            } else if (routerPos != null && routerSlot >= 0) {
                return getInstalledModule(player.level());
            }
        } else if (itemType == ItemType.FILTER) {
            if (hand != null) {
                return getFilterForStack(player.getItemInHand(hand));
            } else if (routerPos != null && routerSlot >= 0) {
                return getFilterForStack(getInstalledModule(player.level()));
            }
        }
        return ItemStack.EMPTY;
    }

    @Nonnull
    public ItemStack getModuleStack(Player player) {
        if (!formatValid) return ItemStack.EMPTY;
        if (hand != null) {
            return player.getItemInHand(hand).getItem() instanceof ModuleItem ? player.getItemInHand(hand) : ItemStack.EMPTY;
        } else if (routerPos != null) {
            return getInstalledModule(player.level());
        } else {
            return ItemStack.EMPTY;
        }
    }

    public Optional<ModularRouterBlockEntity> getRouter(Level world) {
        return routerPos == null || !world.isLoaded(routerPos)
                ? Optional.empty()
                : world.getBlockEntity(routerPos, ModBlockEntities.MODULAR_ROUTER.get());
    }

    @Nonnull
    private ItemStack getInstalledModule(Level world) {
        return getRouter(world)
                .map(router -> routerSlot >= 0 && routerSlot < router.getModules().getSlots()
                        ? router.getModules().getStackInSlot(routerSlot)
                        : ItemStack.EMPTY)
                .orElse(ItemStack.EMPTY);
    }

    @Nonnull
    private ItemStack getFilterForStack(@Nonnull ItemStack stack) {
        if (stack.getItem() instanceof SmartFilterItem) {
            return stack;
        } else if (stack.getItem() instanceof ModuleItem && filterSlot >= 0) {
            BaseModuleHandler.ModuleFilterHandler handler = new BaseModuleHandler.ModuleFilterHandler(stack, null);
            return filterSlot < handler.getSlots() ? handler.getStackInSlot(filterSlot) : ItemStack.EMPTY;
        } else {
            return ItemStack.EMPTY;
        }
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof MFLocator other)) return false;
        return itemType == other.itemType
                && formatValid == other.formatValid
                && hand == other.hand
                && Objects.equals(routerPos, other.routerPos)
                && routerSlot == other.routerSlot
                && filterSlot == other.filterSlot;
    }

    @Override
    public int hashCode() {
        return Objects.hash(itemType, formatValid, hand, routerPos, routerSlot, filterSlot);
    }
}
