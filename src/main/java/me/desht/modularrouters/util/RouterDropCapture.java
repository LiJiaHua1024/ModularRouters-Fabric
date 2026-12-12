package me.desht.modularrouters.util;

import me.desht.modularrouters.util.fake_player.RouterFakePlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

/** Captures item entities spawned while a router fake player breaks a block. */
public final class RouterDropCapture {
    private static final ThreadLocal<RouterFakePlayer> ACTIVE = new ThreadLocal<>();

    private RouterDropCapture() {
    }

    public static void start(RouterFakePlayer player) {
        ACTIVE.set(player);
    }

    public static void stop() {
        ACTIVE.remove();
    }

    public static boolean capture(ItemEntity entity) {
        RouterFakePlayer player = ACTIVE.get();
        if (player == null || !entity.isAlive()) return false;
        ItemStack excess = player.tryInsertIntoRouter(entity.getItem());
        if (excess.isEmpty()) {
            return true;
        }
        if (excess.getCount() < entity.getItem().getCount()) {
            entity.setItem(excess);
        }
        return false;
    }
}
