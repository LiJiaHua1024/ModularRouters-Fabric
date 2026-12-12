package me.desht.modularrouters.porting.items;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.SlottedStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Adapts Fabric Transfer API item storage to the port's slot-oriented item handler. */
public class ItemStorageHandler implements IItemHandler {
    private final Storage<ItemVariant> storage;

    public ItemStorageHandler(Storage<ItemVariant> storage) {
        this.storage = storage;
    }

    private List<StorageView<ItemVariant>> views() {
        List<StorageView<ItemVariant>> result = new ArrayList<>();
        if (storage instanceof SlottedStorage<ItemVariant> slotted) {
            for (int i = 0; i < slotted.getSlotCount(); i++) result.add(slotted.getSlot(i));
        } else {
            for (StorageView<ItemVariant> view : storage) result.add(view);
            if (result.isEmpty()) result.add(null);
        }
        return result;
    }

    private StorageView<ItemVariant> view(int slot) {
        List<StorageView<ItemVariant>> views = views();
        return slot >= 0 && slot < views.size() ? views.get(slot) : null;
    }

    @Override
    public int getSlots() {
        return Math.max(1, views().size());
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        StorageView<ItemVariant> view = view(slot);
        if (view == null || view.isResourceBlank() || view.getAmount() <= 0) return ItemStack.EMPTY;
        return view.getResource().toStack((int) Math.min(Integer.MAX_VALUE, view.getAmount()));
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (stack.isEmpty()) return ItemStack.EMPTY;
        Storage<ItemVariant> target = storage;
        if (storage instanceof SlottedStorage<ItemVariant> slotted) {
            if (slot < 0 || slot >= slotted.getSlotCount()) return stack;
            target = slotted.getSlot(slot);
        } else if (slot != 0) {
            return stack;
        }
        try (Transaction tx = Transaction.openNested(Transaction.getCurrentUnsafe())) {
            long inserted = target.insert(ItemVariant.of(stack), stack.getCount(), tx);
            if (!simulate) tx.commit();
            return inserted == stack.getCount() ? ItemStack.EMPTY : stack.copyWithCount((int) (stack.getCount() - inserted));
        }
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        if (amount <= 0) return ItemStack.EMPTY;
        ItemStack existing = getStackInSlot(slot);
        if (existing.isEmpty()) return ItemStack.EMPTY;
        Storage<ItemVariant> target = storage;
        if (storage instanceof SlottedStorage<ItemVariant> slotted) {
            if (slot < 0 || slot >= slotted.getSlotCount()) return ItemStack.EMPTY;
            target = slotted.getSlot(slot);
        } else {
            List<StorageView<ItemVariant>> views = views();
            if (slot < 0 || slot >= views.size() || !(views.get(slot) instanceof Storage<?>)) return ItemStack.EMPTY;
            @SuppressWarnings("unchecked")
            Storage<ItemVariant> viewStorage = (Storage<ItemVariant>) views.get(slot);
            target = viewStorage;
        }
        try (Transaction tx = Transaction.openNested(Transaction.getCurrentUnsafe())) {
            long extracted = target.extract(ItemVariant.of(existing), amount, tx);
            if (!simulate) tx.commit();
            return extracted <= 0 ? ItemStack.EMPTY : existing.copyWithCount((int) extracted);
        }
    }

    @Override
    public int getSlotLimit(int slot) {
        StorageView<ItemVariant> view = view(slot);
        return view == null ? 64 : (int) Math.min(Integer.MAX_VALUE, Math.max(1, view.getCapacity()));
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return insertItem(slot, stack.copyWithCount(1), true).isEmpty();
    }

    public Storage<ItemVariant> getStorage() {
        return storage;
    }
}
