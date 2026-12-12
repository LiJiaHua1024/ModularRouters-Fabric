package me.desht.modularrouters.event;

import me.desht.modularrouters.container.handler.AugmentHandler;
import me.desht.modularrouters.item.IPlayerOwned;
import me.desht.modularrouters.item.module.ModuleItem;
import me.desht.modularrouters.porting.items.ItemHandlerHelper;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class MiscEventHandler {
    private MiscEventHandler() {
    }

    public static void onItemCrafted(Player player, ItemStack stack, Container inventory) {
        if (stack.getItem() instanceof IPlayerOwned playerOwned) {
            // player-owned items get tagged with the creator's name & ID
            playerOwned.setOwner(stack, player);
        }
        if (stack.getItem() instanceof ModuleItem) {
            // if self-crafting a module to reset it; retrieve any augments in the module
            ItemStack moduleStack = ItemStack.EMPTY;
            for (int i = 0; i < inventory.getContainerSize(); i++) {
                ItemStack s = inventory.getItem(i);
                if (!s.isEmpty()) {
                    if (s.getItem() == stack.getItem()) {
                        moduleStack = s;
                    } else {
                        break;
                    }
                }
            }
            if (!moduleStack.isEmpty()) {
                AugmentHandler h = new AugmentHandler(moduleStack, null);
                for (int i = 0; i < h.getSlots(); i++) {
                    ItemHandlerHelper.giveItemToPlayer(player, h.getStackInSlot(i));
                }
            }
        }
    }
}
