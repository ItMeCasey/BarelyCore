package com.itmecasey.barelycore.forge.platform;

import com.itmecasey.barelycore.api.compat.BarelyCoreFluidStack;
import com.itmecasey.barelycore.api.compat.BarelyCoreForge;
import com.itmecasey.barelycore.api.storage.BarelyCoreBattery;
import com.itmecasey.barelycore.api.storage.BarelyCoreTank;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

/** Core's tank and battery seen as Forge handlers. */
final class ForgeStorageViews {
    private ForgeStorageViews() {}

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
            return BarelyCoreForge.toForge(tank.getStack(index));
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
            return tank.insert(BarelyCoreForge.fromForge(resource), action.simulate());
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            BarelyCoreFluidStack held = tank.getStack(0);
            if (resource.isEmpty() || !getFluidInTank(0).isFluidEqual(resource)) return FluidStack.EMPTY;
            return held.isEmpty() ? FluidStack.EMPTY : drain(resource.getAmount(), action);
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            return BarelyCoreForge.toForge(tank.extract(0, maxDrain, action.simulate()));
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
