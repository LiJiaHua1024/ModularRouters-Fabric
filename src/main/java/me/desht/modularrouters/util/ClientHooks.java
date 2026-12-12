package me.desht.modularrouters.util;

import me.desht.modularrouters.block.tile.ModularRouterBlockEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.Optional;

/**
 * Server-safe facade for behaviour which only has a real implementation on the physical client.
 */
public final class ClientHooks {
    public interface Handler {
        Optional<ModularRouterBlockEntity> getOpenItemRouter();
        void resyncGui(ItemStack stack);
        boolean isModuleInfoKeyDown();
        boolean hasShiftDown();
        Component moduleInfoKeyName();
        Component configureKeyName();
        Slot getHoveredSlot();
        void openFilterGui(MFLocator locator);
        void openSyncGui(ItemStack stack, InteractionHand hand);
    }

    private static final Handler NO_OP = new Handler() {
        @Override public Optional<ModularRouterBlockEntity> getOpenItemRouter() { return Optional.empty(); }
        @Override public void resyncGui(ItemStack stack) {}
        @Override public boolean isModuleInfoKeyDown() { return false; }
        @Override public boolean hasShiftDown() { return false; }
        @Override public Component moduleInfoKeyName() { return Component.empty(); }
        @Override public Component configureKeyName() { return Component.empty(); }
        @Override public Slot getHoveredSlot() { return null; }
        @Override public void openFilterGui(MFLocator locator) {}
        @Override public void openSyncGui(ItemStack stack, InteractionHand hand) {}
    };

    private static Handler handler = NO_OP;

    private ClientHooks() {}

    public static void init(Handler clientHandler) {
        handler = clientHandler;
    }

    public static Optional<ModularRouterBlockEntity> getOpenItemRouter() { return handler.getOpenItemRouter(); }
    public static void resyncGui(ItemStack stack) { handler.resyncGui(stack); }
    public static boolean isModuleInfoKeyDown() { return handler.isModuleInfoKeyDown(); }
    public static boolean hasShiftDown() { return handler.hasShiftDown(); }
    public static Component moduleInfoKeyName() { return handler.moduleInfoKeyName(); }
    public static Component configureKeyName() { return handler.configureKeyName(); }
    public static Slot getHoveredSlot() { return handler.getHoveredSlot(); }
    public static void openFilterGui(MFLocator locator) { handler.openFilterGui(locator); }
    public static void openSyncGui(ItemStack stack, InteractionHand hand) { handler.openSyncGui(stack, hand); }
}
