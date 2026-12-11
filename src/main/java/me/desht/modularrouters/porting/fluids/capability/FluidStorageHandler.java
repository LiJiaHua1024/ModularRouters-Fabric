package me.desht.modularrouters.porting.fluids.capability;

import me.desht.modularrouters.porting.fluids.FluidStack;
import me.desht.modularrouters.porting.fluids.FluidTransfer;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.SlottedStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;

import java.util.ArrayList;
import java.util.List;

/** Adapts a Fabric Transfer API fluid storage to the port's millibucket-oriented handler. */
public class FluidStorageHandler implements IFluidHandler {
    protected final Storage<FluidVariant> storage;

    public FluidStorageHandler(Storage<FluidVariant> storage) {
        this.storage = storage;
    }

    private List<StorageView<FluidVariant>> views() {
        List<StorageView<FluidVariant>> result = new ArrayList<>();
        if (storage instanceof SlottedStorage<FluidVariant> slotted) {
            for (int i = 0; i < slotted.getSlotCount(); i++) result.add(slotted.getSlot(i));
        } else {
            for (StorageView<FluidVariant> view : storage) result.add(view);
            if (result.isEmpty()) result.add(null);
        }
        return result;
    }

    @Override
    public int getTanks() {
        return Math.max(1, views().size());
    }

    private StorageView<FluidVariant> view(int tank) {
        List<StorageView<FluidVariant>> views = views();
        return tank >= 0 && tank < views.size() ? views.get(tank) : null;
    }

    @Override
    public FluidStack getFluidInTank(int tank) {
        StorageView<FluidVariant> view = view(tank);
        return view == null || view.isResourceBlank() ? FluidStack.EMPTY.copy() : FluidTransfer.fromVariant(view.getResource(), view.getAmount());
    }

    @Override
    public int getTankCapacity(int tank) {
        StorageView<FluidVariant> view = view(tank);
        return view == null ? 0 : FluidTransfer.dropletsToMb(view.getCapacity());
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack) {
        return stack != null && !stack.isEmpty();
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        if (resource == null || resource.isEmpty()) return 0;
        try (Transaction tx = Transaction.openOuter()) {
            long inserted = storage.insert(FluidTransfer.toVariant(resource), FluidTransfer.mbToDroplets(resource.getAmount()), tx);
            if (action.execute()) tx.commit();
            return FluidTransfer.dropletsToMb(inserted);
        }
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        if (resource == null || resource.isEmpty()) return FluidStack.EMPTY.copy();
        try (Transaction tx = Transaction.openOuter()) {
            long extracted = storage.extract(FluidTransfer.toVariant(resource), FluidTransfer.mbToDroplets(resource.getAmount()), tx);
            if (action.execute()) tx.commit();
            return resource.copyWithAmount(FluidTransfer.dropletsToMb(extracted));
        }
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        if (maxDrain <= 0) return FluidStack.EMPTY.copy();
        for (StorageView<FluidVariant> view : storage.nonEmptyViews()) {
            FluidVariant variant = view.getResource();
            try (Transaction tx = Transaction.openOuter()) {
                long extracted = storage.extract(variant, FluidTransfer.mbToDroplets(maxDrain), tx);
                if (action.execute()) tx.commit();
                FluidStack result = FluidTransfer.fromVariant(variant, extracted);
                if (!result.isEmpty()) return result;
            }
        }
        return FluidStack.EMPTY.copy();
    }

    public Storage<FluidVariant> getStorage() {
        return storage;
    }
}
