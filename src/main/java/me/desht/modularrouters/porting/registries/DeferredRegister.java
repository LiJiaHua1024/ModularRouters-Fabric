package me.desht.modularrouters.porting.registries;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class DeferredRegister<T> {
    private final Registry<T> registry;
    private final String namespace;
    private final List<Pending> pending = new ArrayList<>();
    private boolean registered;

    private DeferredRegister(ResourceKey<? extends Registry<T>> registryKey, String namespace) {
        this.namespace = namespace;
        this.registry = lookup(registryKey);
    }

    private DeferredRegister(Registry<T> registry, String namespace) {
        this.namespace = namespace;
        this.registry = registry;
    }

    @SuppressWarnings("unchecked")
    private static <T> Registry<T> lookup(ResourceKey<? extends Registry<T>> key) {
        return (Registry<T>) BuiltInRegistries.REGISTRY.get(key.location());
    }

    public static <T> DeferredRegister<T> create(ResourceKey<? extends Registry<T>> registryKey, String namespace) {
        return new DeferredRegister<>(registryKey, namespace);
    }

    public static <T> DeferredRegister<T> create(Registry<T> registry, String namespace) {
        return new DeferredRegister<>(registry, namespace);
    }

    public static Blocks createBlocks(String namespace) {
        return new Blocks(namespace);
    }

    public static Items createItems(String namespace) {
        return new Items(namespace);
    }

    public <S extends T> RegistryObject<S> register(String name, Supplier<? extends S> supplier) {
        if (registered) {
            throw new IllegalStateException("Cannot add entries after register() for namespace " + namespace);
        }
        ResourceKey<T> key = ResourceKey.create(registry.key(), new ResourceLocation(namespace, name));
        RegistryObject<S> holder = new RegistryObject<>(key, supplier);
        pending.add(new Pending(key, holder, supplier));
        return holder;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public List<RegistryObject<T>> getEntries() {
        List<RegistryObject<T>> result = new ArrayList<>();
        for (Pending entry : pending) {
            result.add((RegistryObject<T>) (RegistryObject) entry.holder());
        }
        return result;
    }

    public void register() {
        if (registered) return;
        registered = true;
        for (Pending entry : pending) {
            entry.registerRaw(registry);
        }
    }

    private record Pending(ResourceKey<?> key, DeferredHolder<?, ?> holder, Supplier<?> supplier) {
        @SuppressWarnings({"unchecked", "rawtypes"})
        void registerRaw(Registry registry) {
            Object value = supplier.get();
            Registry.register(registry, key.location(), value);
            ((DeferredHolder) holder).bind(value);
        }
    }

    public static class Blocks extends DeferredRegister<Block> {
        private Blocks(String namespace) {
            super(Registries.BLOCK, namespace);
        }
    }

    public static class Items extends DeferredRegister<Item> {
        private Items(String namespace) {
            super(Registries.ITEM, namespace);
        }
    }

    boolean registered() {
        return registered;
    }

    String namespace() {
        return namespace;
    }
}
