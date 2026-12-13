package me.desht.modularrouters.util.transfer;

import me.desht.modularrouters.block.tile.ModularRouterBlockEntity;
import me.desht.modularrouters.porting.items.ItemHandlerSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;

import java.util.Collections;
import java.util.Iterator;

/** Dynamic item-fluid view of the router's single buffer slot. */
public class RouterFluidStorage implements Storage<FluidVariant> {
    private final ModularRouterBlockEntity router;

    public RouterFluidStorage(ModularRouterBlockEntity router) {
        this.router = router;
    }

    private Storage<FluidVariant> underlying() {
        ItemHandlerSlotStorage bufferSlot = router.getBufferStorage();
        if (bufferSlot.isResourceBlank()) return Storage.empty();
        ContainerItemContext context = ContainerItemContext.ofSingleSlot(bufferSlot);
        Storage<FluidVariant> storage = context.find(FluidStorage.ITEM);
        return storage == null ? Storage.empty() : storage;
    }

    @Override
    public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
        return underlying().insert(resource, maxAmount, transaction);
    }

    @Override
    public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
        return underlying().extract(resource, maxAmount, transaction);
    }

    @Override
    public Iterator<StorageView<FluidVariant>> iterator() {
        Storage<FluidVariant> storage = underlying();
        return storage == null ? Collections.emptyIterator() : storage.iterator();
    }
}
