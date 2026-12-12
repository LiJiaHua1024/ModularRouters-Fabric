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
        FluidVariant variant = FluidTransfer.toVariant(resource);
        int acceptedMb = FluidTransfer.dropletsToMb(simulateInsert(variant, FluidTransfer.mbToDroplets(resource.getAmount())));
        if (!action.execute() || acceptedMb == 0) return acceptedMb;

        long acceptedDroplets = FluidTransfer.mbToDroplets(acceptedMb);
        try (Transaction tx = Transaction.openNested(Transaction.getCurrentUnsafe())) {
            long inserted = storage.insert(variant, acceptedDroplets, tx);
            if (inserted == acceptedDroplets) {
                tx.commit();
                return acceptedMb;
            }
        }
        return 0;
    }

    private long simulateInsert(FluidVariant variant, long maxDroplets) {
        try (Transaction tx = Transaction.openNested(Transaction.getCurrentUnsafe())) {
            return storage.insert(variant, maxDroplets, tx);
        }
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        if (resource == null || resource.isEmpty()) return FluidStack.EMPTY.copy();
        return drainExact(resource, FluidTransfer.toVariant(resource), resource.getAmount(), action);
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        if (maxDrain <= 0) return FluidStack.EMPTY.copy();
        for (StorageView<FluidVariant> view : storage.nonEmptyViews()) {
            FluidStack template = FluidTransfer.fromVariant(view.getResource(), maxDrain);
            FluidStack result = drainExact(template, view.getResource(), maxDrain, action);
            if (!result.isEmpty()) return result;
        }
        return FluidStack.EMPTY.copy();
    }

    private FluidStack drainExact(FluidStack template, FluidVariant variant, int maxDrainMb, FluidAction action) {
        int availableMb = FluidTransfer.dropletsToMb(simulateExtract(variant, FluidTransfer.mbToDroplets(maxDrainMb)));
        if (!action.execute() || availableMb == 0) {
            return template.copyWithAmount(availableMb);
        }

        long availableDroplets = FluidTransfer.mbToDroplets(availableMb);
        try (Transaction tx = Transaction.openNested(Transaction.getCurrentUnsafe())) {
            long extracted = storage.extract(variant, availableDroplets, tx);
            if (extracted == availableDroplets) {
                tx.commit();
                return template.copyWithAmount(availableMb);
            }
        }
        return FluidStack.EMPTY.copy();
    }

    private long simulateExtract(FluidVariant variant, long maxDroplets) {
        try (Transaction tx = Transaction.openNested(Transaction.getCurrentUnsafe())) {
            return storage.extract(variant, maxDroplets, tx);
        }
    }

    public Storage<FluidVariant> getStorage() {
        return storage;
    }
}
