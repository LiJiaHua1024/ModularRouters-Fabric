package me.desht.modularrouters.porting.items.wrapper;

import me.desht.modularrouters.porting.items.IItemHandlerModifiable;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

public class InvWrapper implements IItemHandlerModifiable {
    protected final Container inv;

    public InvWrapper(Container inv) {
        this.inv = inv;
    }

    @Override
    public int getSlots() {
        return inv.getContainerSize();
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return inv.getItem(slot);
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (stack.isEmpty()) return ItemStack.EMPTY;
        ItemStack existing = inv.getItem(slot);
        int limit = Math.min(inv.getMaxStackSize(), stack.getMaxStackSize());
        if (!existing.isEmpty()) {
            if (!ItemStack.isSameItemSameTags(stack, existing)) return stack;
            limit -= existing.getCount();
        }
        if (limit <= 0 || !inv.canPlaceItem(slot, stack)) return stack;
        int inserted = Math.min(stack.getCount(), limit);
        if (!simulate) {
            if (existing.isEmpty()) {
                inv.setItem(slot, inserted == stack.getCount() ? stack.copy() : stack.copyWithCount(inserted));
            } else {
                existing.grow(inserted);
                inv.setChanged();
            }
        }
        return inserted == stack.getCount() ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - inserted);
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        if (amount <= 0) return ItemStack.EMPTY;
        ItemStack existing = inv.getItem(slot);
        if (existing.isEmpty()) return ItemStack.EMPTY;
        int extracted = Math.min(amount, existing.getCount());
        ItemStack result = existing.copyWithCount(extracted);
        if (!simulate) {
            inv.removeItem(slot, extracted);
        }
        return result;
    }

    @Override
    public int getSlotLimit(int slot) {
        return inv.getMaxStackSize();
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return inv.canPlaceItem(slot, stack);
    }

    @Override
    public void setStackInSlot(int slot, ItemStack stack) {
        inv.setItem(slot, stack);
    }
}
