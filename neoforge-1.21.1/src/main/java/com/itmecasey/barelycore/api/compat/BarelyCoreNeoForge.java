package com.itmecasey.barelycore.api.compat;

import java.util.Objects;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/** NeoForge only: views a mod's own handler as a BarelyCore storage. */
public final class BarelyCoreNeoForge {
    private BarelyCoreNeoForge() {}

    public static FluidStack toNeoForge(BarelyCoreFluidStack stack) {
        return stack.isEmpty() ? FluidStack.EMPTY : new FluidStack(
                BuiltInRegistries.FLUID.wrapAsHolder(stack.fluid()), stack.amount(), stack.components());
    }

    public static BarelyCoreFluidStack fromNeoForge(FluidStack stack) {
        return stack.isEmpty() ? BarelyCoreFluidStack.EMPTY
                : new BarelyCoreFluidStack(stack.getFluid(), stack.getComponentsPatch(), stack.getAmount());
    }

    public static BarelyCoreItemStorage items(IItemHandler handler) {
        Objects.requireNonNull(handler, "handler");
        return new BarelyCoreItemStorage() {
            @Override
            public int size() {
                return handler.getSlots();
            }

            @Override
            public ItemStack getStack(int slot) {
                return handler.getStackInSlot(slot).copy();
            }

            @Override
            public ItemStack insert(ItemStack stack, boolean simulate) {
                Objects.requireNonNull(stack, "stack");
                return ItemHandlerHelper.insertItem(handler, stack.copy(), simulate);
            }

            @Override
            public ItemStack insertSlot(int slot, ItemStack stack, boolean simulate) {
                Objects.requireNonNull(stack, "stack");
                return handler.insertItem(slot, stack.copy(), simulate);
            }

            @Override
            public ItemStack extract(int slot, int amount, boolean simulate) {
                return amount <= 0 ? ItemStack.EMPTY : handler.extractItem(slot, amount, simulate);
            }
        };
    }

    public static BarelyCoreFluidStorage fluids(IFluidHandler handler) {
        Objects.requireNonNull(handler, "handler");
        return new BarelyCoreFluidStorage() {
            @Override
            public int size() {
                return handler.getTanks();
            }

            @Override
            public int capacity(int tank) {
                return handler.getTankCapacity(tank);
            }

            @Override
            public BarelyCoreFluidStack getStack(int tank) {
                return fromNeoForge(handler.getFluidInTank(tank));
            }

            @Override
            public int insert(BarelyCoreFluidStack stack, boolean simulate) {
                Objects.requireNonNull(stack, "stack");
                return stack.isEmpty() ? 0 : handler.fill(toNeoForge(stack), action(simulate));
            }

            @Override
            public BarelyCoreFluidStack extract(int tank, int amount, boolean simulate) {
                FluidStack held = handler.getFluidInTank(tank);
                if (amount <= 0 || held.isEmpty()) return BarelyCoreFluidStack.EMPTY;
                return fromNeoForge(handler.drain(held.copyWithAmount(amount), action(simulate)));
            }
        };
    }

    public static BarelyCoreEnergyStorage energy(IEnergyStorage handler) {
        Objects.requireNonNull(handler, "handler");
        return new BarelyCoreEnergyStorage() {
            @Override
            public int amount() {
                return handler.getEnergyStored();
            }

            @Override
            public int capacity() {
                return handler.getMaxEnergyStored();
            }

            @Override
            public int insert(int amount, boolean simulate) {
                return amount <= 0 ? 0 : handler.receiveEnergy(amount, simulate);
            }

            @Override
            public int extract(int amount, boolean simulate) {
                return amount <= 0 ? 0 : handler.extractEnergy(amount, simulate);
            }
        };
    }

    private static IFluidHandler.FluidAction action(boolean simulate) {
        return simulate ? IFluidHandler.FluidAction.SIMULATE : IFluidHandler.FluidAction.EXECUTE;
    }
}
