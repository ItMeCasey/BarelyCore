package com.itmecasey.barelycore.api.compat;

import java.util.Objects;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;

/** Forge only: views a mod's own Forge handler as a BarelyCore storage. */
public final class BarelyCoreForge {
    private BarelyCoreForge() {}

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
                return stack.isEmpty() ? ItemStack.EMPTY : ItemHandlerHelper.insertItem(handler, stack.copy(), simulate);
            }

            @Override
            public ItemStack insertSlot(int slot, ItemStack stack, boolean simulate) {
                Objects.requireNonNull(stack, "stack");
                return stack.isEmpty() ? ItemStack.EMPTY : handler.insertItem(slot, stack.copy(), simulate);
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
                return fromForge(handler.getFluidInTank(tank));
            }

            @Override
            public int insert(BarelyCoreFluidStack stack, boolean simulate) {
                Objects.requireNonNull(stack, "stack");
                return stack.isEmpty() ? 0 : handler.fill(toForge(stack), action(simulate));
            }

            @Override
            public BarelyCoreFluidStack extract(int tank, int amount, boolean simulate) {
                FluidStack held = handler.getFluidInTank(tank);
                if (amount <= 0 || held.isEmpty()) return BarelyCoreFluidStack.EMPTY;
                FluidStack wanted = new FluidStack(held, amount);
                return fromForge(handler.drain(wanted, action(simulate)));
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

    /** Forge fluid stacks carry NBT, so the component patch travels as its NBT form. */
    public static FluidStack toForge(BarelyCoreFluidStack stack) {
        if (stack.isEmpty()) return FluidStack.EMPTY;
        if (stack.components().isEmpty()) return new FluidStack(stack.fluid(), stack.amount());
        Tag tag = DataComponentPatch.CODEC.encodeStart(NbtOps.INSTANCE, stack.components()).getOrThrow();
        return new FluidStack(stack.fluid(), stack.amount(), (CompoundTag) tag);
    }

    public static BarelyCoreFluidStack fromForge(FluidStack stack) {
        if (stack.isEmpty()) return BarelyCoreFluidStack.EMPTY;
        CompoundTag tag = stack.getTag();
        DataComponentPatch patch = tag == null ? DataComponentPatch.EMPTY
                : DataComponentPatch.CODEC.parse(NbtOps.INSTANCE, tag).result().orElse(DataComponentPatch.EMPTY);
        return new BarelyCoreFluidStack(stack.getFluid(), patch, stack.getAmount());
    }

    private static IFluidHandler.FluidAction action(boolean simulate) {
        return simulate ? IFluidHandler.FluidAction.SIMULATE : IFluidHandler.FluidAction.EXECUTE;
    }
}
