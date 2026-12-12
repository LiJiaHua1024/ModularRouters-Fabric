package me.desht.modularrouters.porting.network.handling;

import net.minecraft.world.entity.player.Player;

public interface IPayloadContext {
    Player player();

    static IPayloadContext of(Player player) {
        return () -> player;
    }
}
