package me.desht.modularrouters.porting.items.wrapper;

import me.desht.modularrouters.porting.items.IItemHandler;
import me.desht.modularrouters.porting.items.IItemHandlerModifiable;
import net.minecraft.world.item.ItemStack;

public class RangedWrapper implements IItemHandlerModifiable {
    private final IItemHandler delegate;
    private final int minSlot;
    private final int maxSlot;

    public RangedWrapper(IItemHandler delegate, int minSlot, int maxSlot) {
        this.delegate = delegate;
        this.minSlot = minSlot;
        this.maxSlot = Math.min(maxSlot, delegate.getSlots());
    }

    private int map(int slot) {
        if (slot < 0 || slot >= getSlots()) throw new IndexOutOfBoundsException("Slot " + slot);
        return minSlot + slot;
    }

    @Override
    public int getSlots() {
        return maxSlot - minSlot;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return delegate.getStackInSlot(map(slot));
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        return delegate.insertItem(map(slot), stack, simulate);
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        return delegate.extractItem(map(slot), amount, simulate);
    }

    @Override
    public int getSlotLimit(int slot) {
        return delegate.getSlotLimit(map(slot));
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return delegate.isItemValid(map(slot), stack);
    }

    @Override
    public void setStackInSlot(int slot, ItemStack stack) {
        if (delegate instanceof IItemHandlerModifiable modifiable) {
            modifiable.setStackInSlot(map(slot), stack);
        } else {
            throw new UnsupportedOperationException("Delegate is not modifiable");
        }
    }
}
