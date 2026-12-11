package me.desht.modularrouters.porting.capabilities;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

public class BlockCapability<T, C> {
    @FunctionalInterface
    public interface Finder<T, C> {
        T find(Level level, BlockPos pos, C context);
    }

    private final ResourceLocation id;
    private final Class<T> apiClass;
    private final Class<C> contextClass;
    private final Finder<T, C> finder;

    private BlockCapability(ResourceLocation id, Class<T> apiClass, Class<C> contextClass, Finder<T, C> finder) {
        this.id = id;
        this.apiClass = apiClass;
        this.contextClass = contextClass;
        this.finder = finder;
    }

    public static <T, C> BlockCapability<T, C> create(ResourceLocation id, Class<T> apiClass, Class<C> contextClass, Finder<T, C> finder) {
        return new BlockCapability<>(id, apiClass, contextClass, finder);
    }

    public T find(Level level, BlockPos pos, C context) {
        return finder.find(level, pos, context);
    }

    public Class<T> apiClass() {
        return apiClass;
    }

    public Class<C> contextClass() {
        return contextClass;
    }

    public ResourceLocation id() {
        return id;
    }
}
