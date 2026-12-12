package me.desht.modularrouters.porting.registries;

import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Supplier;

public class DeferredHolder<R, T extends R> implements Supplier<T> {
    private final ResourceKey<R> key;
    private final Supplier<? extends T> supplier;
    private T value;

    DeferredHolder(ResourceKey<R> key, Supplier<? extends T> supplier) {
        this.key = key;
        this.supplier = supplier;
    }

    void bind(T value) {
        this.value = value;
    }

    @Override
    public T get() {
        if (value == null) {
            throw new IllegalStateException("Registry object " + key.location() + " used before registration");
        }
        return value;
    }

    public ResourceLocation getId() {
        return key.location();
    }

    public ResourceKey<R> getKey() {
        return key;
    }

    public boolean is(R value) {
        return value != null && value == get();
    }

    public boolean isPresent() {
        return value != null;
    }

    Supplier<? extends T> supplier() {
        return supplier;
    }
}
