package me.desht.modularrouters.porting.items;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import me.desht.modularrouters.container.handler.BufferHandler;
import net.minecraft.world.item.ItemStack;

/** Transactional single item slot backed by the port's item handler abstraction. */
public class ItemHandlerSlotStorage extends SnapshotParticipant<ItemHandlerSlotStorage.State> implements SingleSlotStorage<ItemVariant> {
    record State(ItemVariant variant, long amount) {
    }

    private final IItemHandler handler;
    private final int slot;
    private ItemVariant variant;
    private long amount;
    private long lastSeenContentsVersion = -1;

    public ItemHandlerSlotStorage(IItemHandler handler, int slot) {
        this.handler = handler;
        this.slot = slot;
        syncFromHandler();
    }

    private void syncFromHandler() {
        ItemStack stack = handler.getStackInSlot(slot);
        variant = stack.isEmpty() ? ItemVariant.blank() : ItemVariant.of(stack);
        amount = stack.isEmpty() ? 0 : stack.getCount();
        if (handler instanceof BufferHandler bufferHandler) {
            lastSeenContentsVersion = bufferHandler.getContentsVersion();
        }
    }

    private void resyncIfExternallyChanged() {
        if (handler instanceof BufferHandler bufferHandler && bufferHandler.getContentsVersion() != lastSeenContentsVersion) {
            syncFromHandler();
        }
    }

    @Override
    protected State createSnapshot() {
        return new State(variant, amount);
    }

    @Override
    protected void readSnapshot(State snapshot) {
        variant = snapshot.variant();
        amount = snapshot.amount();
    }

    @Override
    protected void onFinalCommit() {
        ItemStack newStack = variant.isBlank() || amount <= 0 ? ItemStack.EMPTY : variant.toStack((int) amount);
        if (handler instanceof IItemHandlerModifiable modifiable) {
            modifiable.setStackInSlot(slot, newStack);
        } else {
            handler.extractItem(slot, handler.getStackInSlot(slot).getCount(), false);
            if (!newStack.isEmpty()) {
                ItemStack remainder = handler.insertItem(slot, newStack, false);
                if (!remainder.isEmpty()) {
                    throw new IllegalStateException("Failed to commit item container state to item handler slot");
                }
            }
        }
        if (handler instanceof BufferHandler bufferHandler) {
            lastSeenContentsVersion = bufferHandler.getContentsVersion();
        }
    }

    @Override
    public long insert(ItemVariant resource, long maxAmount, TransactionContext transaction) {
        resyncIfExternallyChanged();
        if (resource.isBlank() || maxAmount <= 0) return 0;
        if (!variant.isBlank() && !variant.equals(resource)) return 0;
        if (!handler.isItemValid(slot, resource.toStack())) return 0;
        long capacity = Math.min(getCapacity(), resource.toStack().getMaxStackSize());
        long inserted = Math.min(maxAmount, Math.max(0L, capacity - amount));
        if (inserted > 0) {
            updateSnapshots(transaction);
            if (variant.isBlank()) variant = resource;
            amount += inserted;
        }
        return inserted;
    }

    @Override
    public long extract(ItemVariant resource, long maxAmount, TransactionContext transaction) {
        resyncIfExternallyChanged();
        if (resource.isBlank() || maxAmount <= 0 || variant.isBlank() || !variant.equals(resource)) return 0;
        long extracted = Math.min(maxAmount, amount);
        if (extracted > 0) {
            updateSnapshots(transaction);
            amount -= extracted;
            if (amount == 0) variant = ItemVariant.blank();
        }
        return extracted;
    }

    @Override
    public boolean isResourceBlank() {
        resyncIfExternallyChanged();
        return variant.isBlank();
    }

    @Override
    public ItemVariant getResource() {
        resyncIfExternallyChanged();
        return variant;
    }

    @Override
    public long getAmount() {
        resyncIfExternallyChanged();
        return amount;
    }

    @Override
    public long getCapacity() {
        return Math.max(1, Math.min(handler.getSlotLimit(slot), 64));
    }
}
