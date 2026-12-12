package me.desht.modularrouters.porting.registries;

import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

public class DeferredRegister<T> {
    private final Registry<T> registry;
    private final String namespace;
    private final List<Pending> pending = new ArrayList<>();
    private boolean registered;

    private DeferredRegister(ResourceKey<? extends Registry<T>> registryKey, String namespace) {
        this.namespace = namespace;
        this.registry = lookup(registryKey);
    }

    @SuppressWarnings("unchecked")
    private static <T> Registry<T> lookup(ResourceKey<? extends Registry<T>> key) {
        return (Registry<T>) BuiltInRegistries.REGISTRY.get(key.location());
    }

    public static <T> DeferredRegister<T> create(ResourceKey<? extends Registry<T>> registryKey, String namespace) {
        return new DeferredRegister<>(registryKey, namespace);
    }

    public static Blocks createBlocks(String namespace) {
        return new Blocks(namespace);
    }

    public static Items createItems(String namespace) {
        return new Items(namespace);
    }

    public static DataComponents createDataComponents(ResourceKey<? extends Registry<DataComponentType<?>>> registryKey, String namespace) {
        return new DataComponents(namespace);
    }

    public <S extends T> DeferredHolder<T, S> register(String name, Supplier<? extends S> supplier) {
        if (registered) {
            throw new IllegalStateException("Cannot add entries after register() for namespace " + namespace);
        }
        ResourceKey<T> key = ResourceKey.create(registry.key(), ResourceLocation.fromNamespaceAndPath(namespace, name));
        DeferredHolder<T, S> holder = new DeferredHolder<>(key, supplier);
        pending.add(new Pending(key, holder, supplier));
        return holder;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public List<DeferredHolder<T, ?>> getEntries() {
        List<DeferredHolder<T, ?>> result = new ArrayList<>();
        for (Pending entry : pending) {
            result.add((DeferredHolder<T, ?>) (DeferredHolder) entry.holder());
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

        @Override
        public <S extends Block> DeferredBlock<S> register(String name, Supplier<? extends S> supplier) {
            if (registered()) {
                throw new IllegalStateException("Cannot add entries after register()");
            }
            ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(namespace(), name));
            DeferredBlock<S> holder = new DeferredBlock<>(key, supplier);
            addPending(key, holder, supplier);
            return holder;
        }
    }

    public static class Items extends DeferredRegister<Item> {
        private Items(String namespace) {
            super(Registries.ITEM, namespace);
        }

        @Override
        public <S extends Item> DeferredItem<S> register(String name, Supplier<? extends S> supplier) {
            if (registered()) {
                throw new IllegalStateException("Cannot add entries after register()");
            }
            ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(namespace(), name));
            DeferredItem<S> holder = new DeferredItem<>(key, supplier);
            addPending(key, holder, supplier);
            return holder;
        }
    }

    public static class DataComponents extends DeferredRegister<DataComponentType<?>> {
        private DataComponents(String namespace) {
            super(Registries.DATA_COMPONENT_TYPE, namespace);
        }

        public <T> Supplier<DataComponentType<T>> registerComponentType(String name, UnaryOperator<DataComponentType.Builder<T>> builder) {
            return register(name, () -> builder.apply(DataComponentType.builder()).build());
        }
    }

    boolean registered() {
        return registered;
    }

    String namespace() {
        return namespace;
    }

    @SuppressWarnings("unchecked")
    <S extends T> void addPending(ResourceKey<T> key, DeferredHolder<T, S> holder, Supplier<? extends S> supplier) {
        pending.add(new Pending(key, holder, supplier));
    }
}
