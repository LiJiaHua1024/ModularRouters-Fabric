package me.desht.modularrouters.porting.energy;

import me.desht.modularrouters.ModularRouters;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;

public final class EnergyAdapters {
    private EnergyAdapters() {
    }

    public static team.reborn.energy.api.EnergyStorage toFabric(IEnergyStorage storage) {
        if (storage instanceof team.reborn.energy.api.EnergyStorage both) return both;
        if (storage instanceof FabricBackedIEnergyStorage fabricBacked) return fabricBacked.fabricStorage();
        return new SnapshotEnergyStorage(storage);
    }

    /**
     * Best-effort transactional view over a non-transactional Forge-style energy storage.
     * Changes are accumulated in memory and applied as one net receive/extract when the
     * outermost Fabric transaction commits, so aborting a nested transaction cannot leave
     * partial energy changes behind in the backing storage.
     */
    private static class SnapshotEnergyStorage extends SnapshotParticipant<Long> implements team.reborn.energy.api.EnergyStorage {
        private final IEnergyStorage storage;
        private int baseEnergy;
        private int pendingEnergy;

        SnapshotEnergyStorage(IEnergyStorage storage) {
            this.storage = storage;
            this.baseEnergy = this.pendingEnergy = storage.getEnergyStored();
        }

        @Override
        protected Long createSnapshot() {
            return (long) pendingEnergy;
        }

        @Override
        protected void readSnapshot(Long snapshot) {
            pendingEnergy = snapshot.intValue();
        }

        @Override
        protected void onFinalCommit() {
            int delta = pendingEnergy - baseEnergy;
            if (delta > 0) {
                receiveNet(delta);
            } else if (delta < 0) {
                extractNet(-delta);
            }
            baseEnergy = pendingEnergy;
        }

        private void receiveNet(int amount) {
            int remaining = amount;
            while (remaining > 0) {
                int received = storage.receiveEnergy(remaining, false);
                if (received <= 0) {
                    ModularRouters.LOGGER.error("energy commit could only receive {}/{} FE", amount - remaining, amount);
                    return;
                }
                remaining -= received;
            }
        }

        private void extractNet(int amount) {
            int remaining = amount;
            while (remaining > 0) {
                int extracted = storage.extractEnergy(remaining, false);
                if (extracted <= 0) {
                    ModularRouters.LOGGER.error("energy commit could only extract {}/{} FE", amount - remaining, amount);
                    return;
                }
                remaining -= extracted;
            }
        }

        @Override
        public long insert(long maxAmount, TransactionContext transaction) {
            if (maxAmount <= 0 || !supportsInsertion()) return 0;
            int max = (int) Math.min(Integer.MAX_VALUE, maxAmount);
            int simulated = storage.receiveEnergy(max, true);
            int headroom = Math.max(0, storage.getMaxEnergyStored() - pendingEnergy);
            int inserted = Math.min(simulated, headroom);
            if (inserted > 0) {
                updateSnapshots(transaction);
                pendingEnergy += inserted;
            }
            return inserted;
        }

        @Override
        public long extract(long maxAmount, TransactionContext transaction) {
            if (maxAmount <= 0 || !supportsExtraction()) return 0;
            int max = (int) Math.min(Integer.MAX_VALUE, maxAmount);
            int simulated = storage.extractEnergy(max, true);
            int extracted = Math.min(simulated, pendingEnergy);
            if (extracted > 0) {
                updateSnapshots(transaction);
                pendingEnergy -= extracted;
            }
            return extracted;
        }

        @Override
        public long getAmount() {
            return pendingEnergy;
        }

        @Override
        public long getCapacity() {
            return storage.getMaxEnergyStored();
        }

        @Override
        public boolean supportsInsertion() {
            return storage.canReceive();
        }

        @Override
        public boolean supportsExtraction() {
            return storage.canExtract();
        }
    }

    private static class FabricBackedIEnergyStorage implements IEnergyStorage {
        private final team.reborn.energy.api.EnergyStorage fabricStorage;

        FabricBackedIEnergyStorage(team.reborn.energy.api.EnergyStorage fabricStorage) {
            this.fabricStorage = fabricStorage;
        }

        team.reborn.energy.api.EnergyStorage fabricStorage() {
            return fabricStorage;
        }

        @Override
        public int receiveEnergy(int maxReceive, boolean simulate) {
            if (!fabricStorage.supportsInsertion()) return 0;
            try (Transaction tx = Transaction.openNested(Transaction.getCurrentUnsafe())) {
                long inserted = fabricStorage.insert(maxReceive, tx);
                if (!simulate) tx.commit();
                return (int) Math.min(Integer.MAX_VALUE, inserted);
            }
        }

        @Override
        public int extractEnergy(int maxExtract, boolean simulate) {
            if (!fabricStorage.supportsExtraction()) return 0;
            try (Transaction tx = Transaction.openNested(Transaction.getCurrentUnsafe())) {
                long extracted = fabricStorage.extract(maxExtract, tx);
                if (!simulate) tx.commit();
                return (int) Math.min(Integer.MAX_VALUE, extracted);
            }
        }

        @Override
        public int getEnergyStored() {
            return (int) Math.min(Integer.MAX_VALUE, fabricStorage.getAmount());
        }

        @Override
        public int getMaxEnergyStored() {
            return (int) Math.min(Integer.MAX_VALUE, fabricStorage.getCapacity());
        }

        @Override
        public boolean canExtract() {
            return fabricStorage.supportsExtraction();
        }

        @Override
        public boolean canReceive() {
            return fabricStorage.supportsInsertion();
        }
    }

    public static IEnergyStorage fromFabric(team.reborn.energy.api.EnergyStorage storage) {
        if (storage instanceof IEnergyStorage both) return both;
        return new FabricBackedIEnergyStorage(storage);
    }
}
