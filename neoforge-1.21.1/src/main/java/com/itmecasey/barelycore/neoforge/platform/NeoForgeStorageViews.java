package com.itmecasey.barelycore.neoforge.platform;

import com.itmecasey.barelycore.api.compat.BarelyCoreEnergyStorage;
import com.itmecasey.barelycore.api.compat.BarelyCoreFluidStorage;
import com.itmecasey.barelycore.api.storage.BarelyCoreEnergyCapabilities;
import com.itmecasey.barelycore.api.compat.BarelyCoreFluidStack;
import com.itmecasey.barelycore.api.compat.BarelyCoreNeoForge;
import com.itmecasey.barelycore.api.storage.BarelyCoreBattery;
import com.itmecasey.barelycore.api.storage.BarelyCoreTank;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/** Core's tank and battery seen as NeoForge handlers. */
final class NeoForgeStorageViews {
    private NeoForgeStorageViews() {}

    static final class Tank implements IFluidHandler {
        private final BarelyCoreTank tank;

        Tank(BarelyCoreTank tank) {
            this.tank = tank;
        }

        @Override
        public int getTanks() {
            return 1;
        }

        @Override
        public FluidStack getFluidInTank(int index) {
            return BarelyCoreNeoForge.toNeoForge(tank.getStack(index));
        }

        @Override
        public int getTankCapacity(int index) {
            return tank.capacity();
        }

        @Override
        public boolean isFluidValid(int index, FluidStack stack) {
            return tank.accepts(stack.getFluid());
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            return tank.insert(BarelyCoreNeoForge.fromNeoForge(resource), action.simulate());
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            BarelyCoreFluidStack held = tank.getStack(0);
            if (resource.isEmpty() || !FluidStack.isSameFluidSameComponents(getFluidInTank(0), resource)) return FluidStack.EMPTY;
            return held.isEmpty() ? FluidStack.EMPTY : drain(resource.getAmount(), action);
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            return BarelyCoreNeoForge.toNeoForge(tank.extract(0, maxDrain, action.simulate()));
        }
    }

    static final class Battery implements IEnergyStorage {
        private final BarelyCoreBattery battery;

        Battery(BarelyCoreBattery battery) {
            this.battery = battery;
        }

        @Override
        public int receiveEnergy(int amount, boolean simulate) {
            return battery.insert(amount, simulate);
        }

        @Override
        public int extractEnergy(int amount, boolean simulate) {
            return battery.extract(amount, simulate);
        }

        @Override
        public int getEnergyStored() {
            return battery.amount();
        }

        @Override
        public int getMaxEnergyStored() {
            return battery.capacity();
        }

        @Override
        public boolean canExtract() {
            return true;
        }

        @Override
        public boolean canReceive() {
            return true;
        }
    }

    static final class FluidStorage implements IFluidHandler {
        private final BarelyCoreFluidStorage storage;

        FluidStorage(BarelyCoreFluidStorage storage) {
            this.storage = storage;
        }

        @Override
        public int getTanks() {
            return storage.size();
        }

        @Override
        public FluidStack getFluidInTank(int index) {
            return BarelyCoreNeoForge.toNeoForge(storage.getStack(index));
        }

        @Override
        public int getTankCapacity(int index) {
            int known = storage.capacity(index);
            if (known >= 0) return known;
            BarelyCoreFluidStack held = storage.getStack(index);
            if (held.isEmpty()) return Integer.MAX_VALUE;
            int space = storage.insert(new BarelyCoreFluidStack(held.fluid(), held.components(), Integer.MAX_VALUE), true);
            return (int) Math.min(Integer.MAX_VALUE, (long) held.amount() + space);
        }

        @Override
        public boolean isFluidValid(int index, FluidStack stack) {
            if (stack.isEmpty()) return false;
            BarelyCoreFluidStack offer = BarelyCoreNeoForge.fromNeoForge(stack);
            BarelyCoreFluidStack held = storage.getStack(index);
            if (!held.isEmpty() && held.fluid() == offer.fluid() && held.components().equals(offer.components())) {
                return true;
            }
            return storage.insert(new BarelyCoreFluidStack(offer.fluid(), offer.components(), 1), true) > 0;
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            return storage.insert(BarelyCoreNeoForge.fromNeoForge(resource), action.simulate());
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            if (resource.isEmpty()) return FluidStack.EMPTY;
            for (int i = 0; i < storage.size(); i++) {
                if (FluidStack.isSameFluidSameComponents(getFluidInTank(i), resource)) {
                    return BarelyCoreNeoForge.toNeoForge(storage.extract(i, resource.getAmount(), action.simulate()));
                }
            }
            return FluidStack.EMPTY;
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            if (maxDrain <= 0) return FluidStack.EMPTY;
            for (int i = 0; i < storage.size(); i++) {
                if (!storage.getStack(i).isEmpty()) {
                    return BarelyCoreNeoForge.toNeoForge(storage.extract(i, maxDrain, action.simulate()));
                }
            }
            return FluidStack.EMPTY;
        }
    }

    static final class EnergyStorageView implements IEnergyStorage {
        private final BarelyCoreEnergyStorage storage;

        EnergyStorageView(BarelyCoreEnergyStorage storage) {
            this.storage = storage;
        }

        @Override
        public int receiveEnergy(int amount, boolean simulate) {
            return storage.insert(amount, simulate);
        }

        @Override
        public int extractEnergy(int amount, boolean simulate) {
            return storage.extract(amount, simulate);
        }

        @Override
        public int getEnergyStored() {
            return storage.amount();
        }

        @Override
        public int getMaxEnergyStored() {
            return storage.capacity();
        }

        @Override
        public boolean canExtract() {
            return !(storage instanceof BarelyCoreEnergyCapabilities caps) || caps.canExtract();
        }

        @Override
        public boolean canReceive() {
            return !(storage instanceof BarelyCoreEnergyCapabilities caps) || caps.canReceive();
        }
    }
}
