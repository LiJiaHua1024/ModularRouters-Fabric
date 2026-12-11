package me.desht.modularrouters.integration.patchouli;

import me.desht.modularrouters.ModularRouters;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.lang.reflect.Method;

public class PatchouliHelper {
    private static final ResourceLocation BOOK_ID = ResourceLocation.fromNamespaceAndPath(ModularRouters.MODID, "book");

    public static ItemStack makePatchouliBook() {
        try {
            Class<?> apiClass = Class.forName("vazkii.patchouli.api.PatchouliAPI");
            Object api = apiClass.getMethod("get").invoke(null);
            Method method = apiClass.getMethod("getBookStack", ResourceLocation.class);
            return (ItemStack) method.invoke(api, BOOK_ID);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Patchouli API is not available despite Patchouli being loaded", e);
        }
    }
}
