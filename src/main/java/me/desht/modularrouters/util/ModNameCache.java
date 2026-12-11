package me.desht.modularrouters.util;

import com.google.common.collect.Maps;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.fabricmc.loader.api.FabricLoader;

import java.util.Map;

/**
 * Maintains a cache of mod id's to "friendly" mod names.
 */
public class ModNameCache {
    private static final Map<String, String> ID_2_NAME = Maps.newHashMap();

    public static void init() {
        FabricLoader.getInstance().getAllMods().forEach(mod -> {
            String displayName = mod.getMetadata().getName();
            ID_2_NAME.put(mod.getMetadata().getId(), displayName);
            ID_2_NAME.put(mod.getMetadata().getId().toLowerCase(), displayName);
        });
        ID_2_NAME.put("minecraft", "Minecraft");
    }

    public static String getModName(ItemStack stack) {
        return getModName(BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace());
    }

    public static String getModName(String modId) {
        return ID_2_NAME.getOrDefault(modId, modId);
    }
}
