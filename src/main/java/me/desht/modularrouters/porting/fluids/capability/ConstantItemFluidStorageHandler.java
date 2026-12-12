package me.desht.modularrouters.porting.fluids.capability;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.minecraft.world.item.ItemStack;

public class ConstantItemFluidStorageHandler extends FluidStorageHandler implements IFluidHandlerItem {
    private final ItemStack container;

    public ConstantItemFluidStorageHandler(Storage<FluidVariant> storage, ItemStack container) {
        super(storage);
        this.container = container.copy();
    }

    @Override
    public ItemStack getContainer() {
        return container.copy();
    }
}
