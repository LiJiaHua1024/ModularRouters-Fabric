package me.desht.modularrouters.porting.items.wrapper;

import me.desht.modularrouters.porting.items.IItemHandlerModifiable;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

public class PlayerOffhandInvWrapper implements IItemHandlerModifiable {
    private final Inventory inv;

    public PlayerOffhandInvWrapper(Inventory inv) {
        this.inv = inv;
    }

    @Override
    public int getSlots() {
        return inv.offhand.size();
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return inv.offhand.get(slot);
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        ItemStack existing = getStackInSlot(slot);
        if (!existing.isEmpty() && !ItemStack.isSameItemSameComponents(existing, stack)) return stack;
        int space = Math.min(stack.getMaxStackSize(), 64) - existing.getCount();
        int inserted = Math.min(space, stack.getCount());
        if (inserted <= 0) return stack;
        if (!simulate) {
            if (existing.isEmpty()) setStackInSlot(slot, stack.copyWithCount(inserted));
            else existing.grow(inserted);
        }
        return inserted == stack.getCount() ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - inserted);
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        ItemStack existing = getStackInSlot(slot);
        if (existing.isEmpty() || amount <= 0) return ItemStack.EMPTY;
        int extracted = Math.min(amount, existing.getCount());
        if (!simulate) {
            if (extracted == existing.getCount()) setStackInSlot(slot, ItemStack.EMPTY);
            else existing.shrink(extracted);
        }
        return existing.copyWithCount(extracted);
    }

    @Override
    public void setStackInSlot(int slot, ItemStack stack) {
        inv.offhand.set(slot, stack);
    }
}
