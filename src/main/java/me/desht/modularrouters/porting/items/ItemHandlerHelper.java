package me.desht.modularrouters.porting.items;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public class ItemHandlerHelper {
    public static boolean canItemStacksStack(ItemStack a, ItemStack b) {
        return !a.isEmpty() && !b.isEmpty() && ItemStack.isSameItemSameTags(a, b);
    }

    public static ItemStack insertItem(IItemHandler dest, ItemStack stack, boolean simulate) {
        if (dest == null || stack.isEmpty()) return stack;
        ItemStack remainder = stack;
        for (int i = 0; i < dest.getSlots(); i++) {
            remainder = dest.insertItem(i, remainder, simulate);
            if (remainder.isEmpty()) return ItemStack.EMPTY;
        }
        return remainder;
    }

    public static ItemStack insertItemStacked(IItemHandler dest, ItemStack stack, boolean simulate) {
        return insertItem(dest, stack, simulate);
    }

    public static void giveItemToPlayer(Player player, ItemStack stack) {
        if (stack.isEmpty() || player.level().isClientSide) return;
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    public static int calcRedstoneFromInventory(IItemHandler handler) {
        int items = 0;
        float capacity = 0.0f;
        for (int i = 0; i < handler.getSlots(); i++) {
            ItemStack stack = handler.getStackInSlot(i);
            if (!stack.isEmpty()) {
                items += stack.getCount();
                capacity += (float) stack.getMaxStackSize();
            }
        }
        if (capacity <= 0.0f) return 0;
        return Math.min(15, Math.round(14.0f * items / capacity) + 1);
    }

    public static ItemStack copyStackWithSize(ItemStack stack, int size) {
        return size == 0 ? ItemStack.EMPTY : stack.copyWithCount(size);
    }
}
