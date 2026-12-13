package me.desht.modularrouters.porting.energy;

import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.Tag;

/**
 * Transaction-aware energy storage used by the Fabric port.  It preserves the
 * integer FE semantics of the original NeoForge API while also implementing
 * Team Reborn's Fabric energy interface.
 */
public class EnergyStorage extends SnapshotParticipant<Long> implements IEnergyStorage, team.reborn.energy.api.EnergyStorage {
    protected int energy;
    protected int capacity;
    protected int maxReceive;
    protected int maxExtract;

    public EnergyStorage(int capacity) {
        this(capacity, capacity, capacity, 0);
    }

    public EnergyStorage(int capacity, int maxTransfer) {
        this(capacity, maxTransfer, maxTransfer, 0);
    }

    public EnergyStorage(int capacity, int maxReceive, int maxExtract) {
        this(capacity, maxReceive, maxExtract, 0);
    }

    public EnergyStorage(int capacity, int maxReceive, int maxExtract, int energy) {
        this.capacity = capacity;
        this.maxReceive = maxReceive;
        this.maxExtract = maxExtract;
        this.energy = Math.max(0, Math.min(capacity, energy));
    }

    @Override
    public int receiveEnergy(int maxReceive, boolean simulate) {
        if (!canReceive() || maxReceive <= 0) return 0;
        int received = Math.min(Math.min(capacity - energy, this.maxReceive), maxReceive);
        if (!simulate && received > 0) {
            energy += received;
            onEnergyChanged();
        }
        return received;
    }

    @Override
    public int extractEnergy(int maxExtract, boolean simulate) {
        if (!canExtract() || maxExtract <= 0) return 0;
        int extracted = Math.min(Math.min(energy, this.maxExtract), maxExtract);
        if (!simulate && extracted > 0) {
            energy -= extracted;
            onEnergyChanged();
        }
        return extracted;
    }

    @Override
    public int getEnergyStored() {
        return energy;
    }

    @Override
    public int getMaxEnergyStored() {
        return capacity;
    }

    public void setEnergyStored(int energy) {
        this.energy = Math.max(0, Math.min(capacity, energy));
        onEnergyChanged();
    }

    protected void onEnergyChanged() {
    }

    @Override
    protected Long createSnapshot() {
        return (long) energy;
    }

    @Override
    protected void readSnapshot(Long snapshot) {
        energy = snapshot.intValue();
    }

    @Override
    protected void onFinalCommit() {
        onEnergyChanged();
    }

    @Override
    public boolean supportsInsertion() {
        return maxReceive > 0;
    }

    @Override
    public long insert(long maxAmount, TransactionContext transaction) {
        if (maxAmount <= 0 || !supportsInsertion()) return 0;
        int inserted = (int) Math.min(Integer.MAX_VALUE, Math.min(maxReceive, Math.min(maxAmount, capacity - energy)));
        if (inserted > 0) {
            updateSnapshots(transaction);
            energy += inserted;
            return inserted;
        }
        return 0;
    }

    @Override
    public boolean supportsExtraction() {
        return maxExtract > 0;
    }

    @Override
    public long extract(long maxAmount, TransactionContext transaction) {
        if (maxAmount <= 0 || !supportsExtraction()) return 0;
        int extracted = (int) Math.min(Integer.MAX_VALUE, Math.min(maxExtract, Math.min(maxAmount, energy)));
        if (extracted > 0) {
            updateSnapshots(transaction);
            energy -= extracted;
            return extracted;
        }
        return 0;
    }

    @Override
    public long getAmount() {
        return energy;
    }

    @Override
    public long getCapacity() {
        return capacity;
    }

    public Tag serializeNBT() {
        return IntTag.valueOf(energy);
    }

    public void deserializeNBT(Tag nbt) {
        if (nbt instanceof IntTag intTag) {
            energy = Math.max(0, Math.min(capacity, intTag.getAsInt()));
        } else if (nbt instanceof CompoundTag tag) {
            energy = Math.max(0, Math.min(capacity, tag.getInt("energy")));
        }
    }
}
