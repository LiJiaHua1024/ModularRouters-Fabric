package me.desht.modularrouters.client.util;

import me.desht.modularrouters.block.tile.ModularRouterBlockEntity;
import me.desht.modularrouters.client.ModularRoutersClient;
import me.desht.modularrouters.client.gui.filter.FilterScreenFactory;
import me.desht.modularrouters.client.gui.upgrade.SyncUpgradeScreen;
import me.desht.modularrouters.util.ClientHooks;
import me.desht.modularrouters.util.MFLocator;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.Optional;

public class ClientHooksImpl implements ClientHooks.Handler {
    @Override
    public Optional<ModularRouterBlockEntity> getOpenItemRouter() {
        return ClientUtil.getOpenItemRouter();
    }

    @Override
    public void resyncGui(ItemStack stack) {
        ClientUtil.resyncGui(stack);
    }

    @Override
    public boolean isModuleInfoKeyDown() {
        return ClientUtil.isKeyDown(ModularRoutersClient.keybindModuleInfo);
    }

    @Override
    public boolean hasShiftDown() {
        return Screen.hasShiftDown();
    }

    @Override
    public Component moduleInfoKeyName() {
        return ModularRoutersClient.keybindModuleInfo.getTranslatedKeyMessage();
    }

    @Override
    public Component configureKeyName() {
        return ModularRoutersClient.keybindConfigure.key.getDisplayName();
    }

    @Override
    public Slot getHoveredSlot() {
        return ClientUtil.getHoveredSlot();
    }

    @Override
    public void openFilterGui(MFLocator locator) {
        FilterScreenFactory.openFilterGui(locator);
    }

    @Override
    public void openSyncGui(ItemStack stack, InteractionHand hand) {
        SyncUpgradeScreen.openSyncGui(stack, hand);
    }
}
