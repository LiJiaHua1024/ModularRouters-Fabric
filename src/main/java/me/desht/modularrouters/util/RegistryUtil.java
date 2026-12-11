package me.desht.modularrouters.util;

import me.desht.modularrouters.ModularRouters;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;

public final class RegistryUtil {
    private RegistryUtil() {
    }

    public static <T> HolderLookup.RegistryLookup<T> lookupOrThrow(ResourceKey<? extends Registry<T>> key) {
        MinecraftServer server = ModularRouters.getCurrentServer();
        if (server != null) {
            return server.registryAccess().lookupOrThrow(key);
        }
        throw new IllegalStateException("No active server registry access for " + key.location());
    }
}
