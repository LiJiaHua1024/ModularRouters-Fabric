package me.desht.modularrouters.container;

import me.desht.modularrouters.block.tile.ModularRouterBlockEntity;
import me.desht.modularrouters.item.module.ModuleItem;
import me.desht.modularrouters.item.smartfilter.SmartFilterItem;
import me.desht.modularrouters.util.MFLocator;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;

public abstract class AbstractSmartFilterMenu extends AbstractMRContainerMenu {
    protected final ItemStack filterStack;
    protected final ItemStack moduleStack;
    protected final ItemStack handStack;
    protected final MFLocator locator;
    protected final ModularRouterBlockEntity router;
    private final int selectedHotbarSlot;

    AbstractSmartFilterMenu(MenuType<?> type, int windowId, Inventory inv, MFLocator locator) {
        super(type, windowId);

        this.locator = locator;
        this.filterStack = locator.getTargetItem(inv.player);
        this.moduleStack = locator.getModuleStack(inv.player);
        this.handStack = locator.hand == null ? ItemStack.EMPTY : inv.player.getItemInHand(locator.hand);
        this.router = locator.getRouter(inv.player.level()).orElse(null);
        this.selectedHotbarSlot = inv.selected;
    }

    @Override
    public boolean stillValid(Player playerIn) {
        if (!(filterStack.getItem() instanceof SmartFilterItem)) {
            return false;
        }

        if (router != null) {
            ItemStack currentFilter = locator.getTargetItem(playerIn);
            return router.canPlayerAccess(playerIn)
                    && !moduleStack.isEmpty()
                    && locator.getModuleStack(playerIn) == moduleStack
                    && !currentFilter.isEmpty()
                    && currentFilter.getItem() == filterStack.getItem();
        }

        if (locator.hand != null) {
            if (playerIn.getItemInHand(locator.hand) != handStack) {
                return false;
            }
            if (handStack.getItem() instanceof SmartFilterItem) {
                return handStack == filterStack;
            }
            if (handStack.getItem() instanceof ModuleItem) {
                ItemStack currentFilter = locator.getTargetItem(playerIn);
                return !currentFilter.isEmpty() && currentFilter.getItem() == filterStack.getItem();
            }
        }

        return false;
    }

    protected boolean isHostInteraction(int slot, int dragType, ClickType clickType) {
        if (router != null || locator.hand == null) {
            return false;
        }
        int hostSlot = slots.size() - 9 + selectedHotbarSlot;
        if (locator.hand == InteractionHand.MAIN_HAND && slot >= 0 && slot < slots.size() && slot == hostSlot) {
            return true;
        }
        if (clickType == ClickType.SWAP) {
            if (locator.hand == InteractionHand.MAIN_HAND && dragType == selectedHotbarSlot) {
                return true;
            }
            if (locator.hand == InteractionHand.OFF_HAND && dragType == 40) {
                return true;
            }
        }
        if (clickType == ClickType.PICKUP_ALL && slot >= 0 && slot < slots.size()) {
            ItemStack clickedStack = slots.get(slot).getItem();
            return !handStack.isEmpty() && !clickedStack.isEmpty() && clickedStack.getItem() == handStack.getItem();
        }
        return false;
    }

    public MFLocator getLocator() {
        return locator;
    }

    public ItemStack getFilterStack() {
        return filterStack;
    }

    public ModularRouterBlockEntity getRouter() {
        return router;
    }
}
