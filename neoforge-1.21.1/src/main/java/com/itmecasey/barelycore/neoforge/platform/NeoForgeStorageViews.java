package com.itmecasey.barelycore.neoforge.platform;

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
}
