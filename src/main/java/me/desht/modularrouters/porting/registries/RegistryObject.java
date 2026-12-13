package me.desht.modularrouters.porting.registries;

import net.minecraft.resources.ResourceKey;

import java.util.function.Supplier;

public class RegistryObject<S> extends DeferredHolder<Object, S> {
    @SuppressWarnings({"unchecked", "rawtypes"})
    public RegistryObject(ResourceKey<?> key, Supplier<? extends S> supplier) {
        super((ResourceKey) key, supplier);
    }

    public boolean isPresent() {
        return get() != null;
    }
}
