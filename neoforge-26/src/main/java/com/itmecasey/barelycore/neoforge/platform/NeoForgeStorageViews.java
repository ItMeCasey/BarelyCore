package com.itmecasey.barelycore.neoforge.platform;

import com.itmecasey.barelycore.api.compat.BarelyCoreFluidStack;
import com.itmecasey.barelycore.api.storage.BarelyCoreBattery;
import com.itmecasey.barelycore.api.storage.BarelyCoreTank;
import java.util.Objects;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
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
}
