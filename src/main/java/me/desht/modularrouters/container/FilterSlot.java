package me.desht.modularrouters.container;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import me.desht.modularrouters.porting.items.IItemHandler;
import me.desht.modularrouters.porting.items.SlotItemHandler;

public class FilterSlot extends SlotItemHandler {
    public FilterSlot(IItemHandler itemHandler, int index, int xPosition, int yPosition) {
        super(itemHandler, index, xPosition, yPosition);
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return !stack.isEmpty() && getItemHandler().isItemValid(getSlotIndex(), stack);
    }

    @Override
    public boolean mayPickup(Player playerIn) {
        return false;
    }
}
