package me.desht.modularrouters.porting.common;

import net.minecraft.server.MinecraftServer;

import javax.annotation.Nullable;

public final class ServerLifecycleHooks {
    private static volatile MinecraftServer currentServer;

    public static void setCurrentServer(@Nullable MinecraftServer server) {
        currentServer = server;
    }

    @Nullable
    public static MinecraftServer getCurrentServer() {
        return currentServer;
    }
}
