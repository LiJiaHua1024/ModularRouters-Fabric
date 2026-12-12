package me.desht.modularrouters.porting.items;

import net.minecraft.world.item.ItemStack;

public interface IItemHandler {
    int getSlots();

    ItemStack getStackInSlot(int slot);

    ItemStack insertItem(int slot, ItemStack stack, boolean simulate);

    ItemStack extractItem(int slot, int amount, boolean simulate);

    default int getSlotLimit(int slot) {
        return 64;
    }

    default boolean isItemValid(int slot, ItemStack stack) {
        return true;
    }
}
