package me.desht.modularrouters.porting.fluids.capability;

import me.desht.modularrouters.porting.items.IItemHandler;
import me.desht.modularrouters.porting.items.ItemHandlerSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.minecraft.world.item.ItemStack;

public class ItemFluidStorageHandler extends FluidStorageHandler implements IFluidHandlerItem {
    private final IItemHandler itemHandler;
    private final int itemSlot;

    private ItemFluidStorageHandler(Storage<FluidVariant> storage, IItemHandler itemHandler, int itemSlot) {
        super(storage);
        this.itemHandler = itemHandler;
        this.itemSlot = itemSlot;
    }

    public static ItemFluidStorageHandler find(IItemHandler itemHandler, int itemSlot) {
        ItemHandlerSlotStorage slotStorage = new ItemHandlerSlotStorage(itemHandler, itemSlot);
        ContainerItemContext context = ContainerItemContext.ofSingleSlot(slotStorage);
        Storage<FluidVariant> storage = context.find(FluidStorage.ITEM);
        return storage == null ? null : new ItemFluidStorageHandler(storage, itemHandler, itemSlot);
    }

    @Override
    public ItemStack getContainer() {
        return itemHandler.getStackInSlot(itemSlot);
    }
}
