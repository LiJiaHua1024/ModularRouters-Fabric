package me.desht.modularrouters.porting.registries;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;

import java.util.function.Supplier;

public class DeferredItem<T extends Item> extends DeferredHolder<Item, T> {
    DeferredItem(ResourceKey<Item> key, Supplier<? extends T> supplier) {
        super(key, supplier);
    }

    public net.minecraft.world.item.ItemStack toStack() {
        return new net.minecraft.world.item.ItemStack(get());
    }

    public net.minecraft.world.item.ItemStack toStack(int count) {
        return new net.minecraft.world.item.ItemStack(get(), count);
    }
}
