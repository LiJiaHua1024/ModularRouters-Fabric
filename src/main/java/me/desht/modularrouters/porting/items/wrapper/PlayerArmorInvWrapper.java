package me.desht.modularrouters.porting.items.wrapper;

import me.desht.modularrouters.porting.items.IItemHandlerModifiable;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

public class PlayerArmorInvWrapper implements IItemHandlerModifiable {
    private final Inventory inv;

    public PlayerArmorInvWrapper(Inventory inv) {
        this.inv = inv;
    }

    @Override
    public int getSlots() {
        return inv.armor.size();
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return inv.armor.get(slot);
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (!getStackInSlot(slot).isEmpty() || stack.isEmpty()) return stack;
        if (!simulate) setStackInSlot(slot, stack.copyWithCount(1));
        return stack.getCount() == 1 ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - 1);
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
    public int getSlotLimit(int slot) {
        return 1;
    }

    @Override
    public void setStackInSlot(int slot, ItemStack stack) {
        inv.armor.set(slot, stack);
    }
}
