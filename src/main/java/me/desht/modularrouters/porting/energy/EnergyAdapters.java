package me.desht.modularrouters.porting.energy;

import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;

public final class EnergyAdapters {
    private EnergyAdapters() {
    }

    public static IEnergyStorage fromFabric(team.reborn.energy.api.EnergyStorage storage) {
        if (storage instanceof IEnergyStorage both) return both;
        return new IEnergyStorage() {
            @Override
            public int receiveEnergy(int maxReceive, boolean simulate) {
                if (!storage.supportsInsertion()) return 0;
                try (Transaction tx = Transaction.openNested(Transaction.getCurrentUnsafe())) {
                    long inserted = storage.insert(maxReceive, tx);
                    if (!simulate) tx.commit();
                    return (int) Math.min(Integer.MAX_VALUE, inserted);
                }
            }

            @Override
            public int extractEnergy(int maxExtract, boolean simulate) {
                if (!storage.supportsExtraction()) return 0;
                try (Transaction tx = Transaction.openNested(Transaction.getCurrentUnsafe())) {
                    long extracted = storage.extract(maxExtract, tx);
                    if (!simulate) tx.commit();
                    return (int) Math.min(Integer.MAX_VALUE, extracted);
                }
            }

            @Override
            public int getEnergyStored() {
                return (int) Math.min(Integer.MAX_VALUE, storage.getAmount());
            }

            @Override
            public int getMaxEnergyStored() {
                return (int) Math.min(Integer.MAX_VALUE, storage.getCapacity());
            }

            @Override
            public boolean canExtract() {
                return storage.supportsExtraction();
            }

            @Override
            public boolean canReceive() {
                return storage.supportsInsertion();
            }
        };
    }
}
