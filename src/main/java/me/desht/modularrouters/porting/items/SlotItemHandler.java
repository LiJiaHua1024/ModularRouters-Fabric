package me.desht.modularrouters.porting.items;

import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class SlotItemHandler extends Slot {
    private final IItemHandler itemHandler;
    private final int index;

    public SlotItemHandler(IItemHandler itemHandler, int index, int xPosition, int yPosition) {
        super(new ItemHandlerContainer(itemHandler), index, xPosition, yPosition);
        this.itemHandler = itemHandler;
        this.index = index;
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return itemHandler.isItemValid(index, stack) && itemHandler.insertItem(index, stack, true).getCount() < stack.getCount();
    }

    @Override
    public boolean mayPickup(net.minecraft.world.entity.player.Player player) {
        return !itemHandler.extractItem(index, 1, true).isEmpty();
    }

    @Override
    public int getMaxStackSize() {
        return Math.min(super.getMaxStackSize(), itemHandler.getSlotLimit(index));
    }

    @Override
    public int getMaxStackSize(ItemStack stack) {
        return Math.min(stack.getMaxStackSize(), getMaxStackSize());
    }

    public IItemHandler getItemHandler() {
        return itemHandler;
    }

    public int getSlotIndex() {
        return index;
    }
}
