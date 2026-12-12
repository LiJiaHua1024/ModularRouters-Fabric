package me.desht.modularrouters.porting.capabilities;

import net.minecraft.resources.ResourceLocation;

public class ItemCapability<T, C> {
    private final ResourceLocation id;
    private final Class<T> apiClass;
    private final Class<C> contextClass;

    private ItemCapability(ResourceLocation id, Class<T> apiClass, Class<C> contextClass) {
        this.id = id;
        this.apiClass = apiClass;
        this.contextClass = contextClass;
    }

    public static <T> ItemCapability<T, Void> createVoid(ResourceLocation id, Class<T> apiClass) {
        return new ItemCapability<>(id, apiClass, Void.class);
    }

    public ResourceLocation id() {
        return id;
    }

    public Class<T> apiClass() {
        return apiClass;
    }

    public Class<C> contextClass() {
        return contextClass;
    }
}
