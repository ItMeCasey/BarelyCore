package com.itmecasey.barelycore.neoforge.platform;

import com.itmecasey.barelycore.api.compat.BarelyCoreEnergyStorage;
import com.itmecasey.barelycore.api.compat.BarelyCoreFluidStack;
import com.itmecasey.barelycore.api.compat.BarelyCoreFluidStorage;
import com.itmecasey.barelycore.api.storage.BarelyCoreBattery;
import com.itmecasey.barelycore.api.storage.BarelyCoreTank;
import java.util.Objects;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.RootCommitJournal;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/** Core's tank and battery seen as NeoForge handlers. */
final class NeoForgeStorageViews {
    private NeoForgeStorageViews() {}

    static final class Tank extends SnapshotJournal<BarelyCoreFluidStack> implements ResourceHandler<FluidResource> {
        private final BarelyCoreTank tank;

        Tank(BarelyCoreTank tank) {
            this.tank = tank;
        }

        @Override
        protected BarelyCoreFluidStack createSnapshot() {
            return tank.getStack(0);
        }

        @Override
        protected void revertToSnapshot(BarelyCoreFluidStack snapshot) {
            tank.set(snapshot);
        }

        @Override
        public int size() {
            return 1;
        }

        @Override
        public FluidResource getResource(int index) {
            var stack = tank.getStack(index);
            return stack.isEmpty() ? FluidResource.EMPTY : FluidResource.of(stack.fluid(), stack.components());
        }

        @Override
        public long getAmountAsLong(int index) {
            return tank.getStack(index).amount();
        }

        @Override
        public long getCapacityAsLong(int index, FluidResource resource) {
            Objects.checkIndex(index, 1);
            return tank.capacity();
        }

        @Override
        public boolean isValid(int index, FluidResource resource) {
            Objects.checkIndex(index, 1);
            return tank.accepts(resource.getFluid());
        }

        @Override
        public int insert(int index, FluidResource resource, int amount, TransactionContext transaction) {
            Objects.checkIndex(index, 1);
            if (amount <= 0 || resource.isEmpty()) return 0;
            updateSnapshots(transaction);
            return tank.insert(new BarelyCoreFluidStack(resource.getFluid(), resource.getComponentsPatch(), amount), false);
        }

        @Override
        public int extract(int index, FluidResource resource, int amount, TransactionContext transaction) {
            Objects.checkIndex(index, 1);
            if (amount <= 0 || resource.isEmpty() || !resource.equals(getResource(index))) return 0;
            updateSnapshots(transaction);
            return tank.extract(index, amount, false).amount();
        }
    }

    static final class Battery extends SnapshotJournal<Integer> implements EnergyHandler {
        private final BarelyCoreBattery battery;

        Battery(BarelyCoreBattery battery) {
            this.battery = battery;
        }

        @Override
        protected Integer createSnapshot() {
            return battery.amount();
        }

        @Override
        protected void revertToSnapshot(Integer snapshot) {
            battery.set(snapshot);
        }

        @Override
        public long getAmountAsLong() {
            return battery.amount();
        }

        @Override
        public long getCapacityAsLong() {
            return battery.capacity();
        }

        @Override
        public int insert(int amount, TransactionContext transaction) {
            if (amount <= 0) return 0;
            updateSnapshots(transaction);
            return battery.insert(amount, false);
        }

        @Override
        public int extract(int amount, TransactionContext transaction) {
            if (amount <= 0) return 0;
            updateSnapshots(transaction);
            return battery.extract(amount, false);
        }
    }

    static final class FluidStorage implements ResourceHandler<FluidResource> {
        private final BarelyCoreFluidStorage storage;

        FluidStorage(BarelyCoreFluidStorage storage) {
            this.storage = storage;
        }

        @Override
        public int size() {
            return storage.size();
        }

        @Override
        public FluidResource getResource(int index) {
            Objects.checkIndex(index, size());
            var stack = storage.getStack(index);
            return stack.isEmpty() ? FluidResource.EMPTY : FluidResource.of(stack.fluid(), stack.components());
        }

        @Override
        public long getAmountAsLong(int index) {
            Objects.checkIndex(index, size());
            return storage.getStack(index).amount();
        }

        @Override
        public long getCapacityAsLong(int index, FluidResource resource) {
            Objects.checkIndex(index, size());
            int known = storage.capacity(index);
            if (known >= 0) return known;
            int current = storage.getStack(index).amount();
            if (resource.isEmpty()) return Math.max(current, Integer.MAX_VALUE);
            int space = storage.insert(
                    new BarelyCoreFluidStack(resource.getFluid(), resource.getComponentsPatch(), Integer.MAX_VALUE), true);
            return Math.min(Integer.MAX_VALUE, (long) current + space);
        }

        @Override
        public boolean isValid(int index, FluidResource resource) {
            Objects.checkIndex(index, size());
            if (resource.isEmpty()) return false;
            var current = storage.getStack(index);
            if (!current.isEmpty() && current.fluid() == resource.getFluid()
                    && current.components().equals(resource.getComponentsPatch())) {
                return true;
            }
            return storage.insert(new BarelyCoreFluidStack(resource.getFluid(), resource.getComponentsPatch(), 1), true) > 0;
        }

        @Override
        public int insert(int index, FluidResource resource, int amount, TransactionContext transaction) {
            Objects.checkIndex(index, size());
            if (amount <= 0 || resource.isEmpty()) return 0;
            var offer = new BarelyCoreFluidStack(resource.getFluid(), resource.getComponentsPatch(), amount);
            int simulated = storage.insert(offer, true);
            if (simulated > 0) {
                var committed = new BarelyCoreFluidStack(resource.getFluid(), resource.getComponentsPatch(), simulated);
                new RootCommitJournal(() -> storage.insert(committed, false)).updateSnapshots(transaction);
            }
            return simulated;
        }

        @Override
        public int extract(int index, FluidResource resource, int amount, TransactionContext transaction) {
            Objects.checkIndex(index, size());
            if (amount <= 0 || resource.isEmpty() || !resource.equals(getResource(index))) return 0;
            var simulated = storage.extract(index, amount, true);
            if (simulated.isEmpty()) return 0;
            int taken = simulated.amount();
            new RootCommitJournal(() -> storage.extract(index, taken, false)).updateSnapshots(transaction);
            return taken;
        }
    }

    static final class EnergyStorageView implements EnergyHandler {
        private final BarelyCoreEnergyStorage storage;

        EnergyStorageView(BarelyCoreEnergyStorage storage) {
            this.storage = storage;
        }

        @Override
        public long getAmountAsLong() {
            return storage.amount();
        }

        @Override
        public long getCapacityAsLong() {
            return storage.capacity();
        }

        @Override
        public int insert(int amount, TransactionContext transaction) {
            if (amount <= 0) return 0;
            int simulated = storage.insert(amount, true);
            if (simulated > 0) {
                new RootCommitJournal(() -> storage.insert(simulated, false)).updateSnapshots(transaction);
            }
            return simulated;
        }

        @Override
        public int extract(int amount, TransactionContext transaction) {
            if (amount <= 0) return 0;
            int simulated = storage.extract(amount, true);
            if (simulated > 0) {
                new RootCommitJournal(() -> storage.extract(simulated, false)).updateSnapshots(transaction);
            }
            return simulated;
        }
    }
}
