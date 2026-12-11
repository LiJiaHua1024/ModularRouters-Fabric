package me.desht.modularrouters.porting.items;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public class ItemHandlerContainer implements Container {
    private final IItemHandler handler;

    public ItemHandlerContainer(IItemHandler handler) {
        this.handler = handler;
    }

    @Override
    public int getContainerSize() {
        return handler.getSlots();
    }

    @Override
    public boolean isEmpty() {
        for (int i = 0; i < handler.getSlots(); i++) {
            if (!handler.getStackInSlot(i).isEmpty()) return false;
        }
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        return handler.getStackInSlot(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        return handler.extractItem(slot, amount, false);
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        ItemStack stack = handler.getStackInSlot(slot);
        if (handler instanceof IItemHandlerModifiable modifiable) {
            modifiable.setStackInSlot(slot, ItemStack.EMPTY);
        } else {
            handler.extractItem(slot, stack.getCount(), false);
        }
        return stack;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        if (handler instanceof IItemHandlerModifiable modifiable) {
            modifiable.setStackInSlot(slot, stack);
        } else {
            handler.extractItem(slot, handler.getStackInSlot(slot).getCount(), false);
            if (!stack.isEmpty()) handler.insertItem(slot, stack, false);
        }
    }

    @Override
    public void setChanged() {
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    @Override
    public void clearContent() {
        for (int i = 0; i < handler.getSlots(); i++) {
            if (handler instanceof IItemHandlerModifiable modifiable) {
                modifiable.setStackInSlot(i, ItemStack.EMPTY);
            } else {
                handler.extractItem(i, Integer.MAX_VALUE, false);
            }
        }
    }
}
