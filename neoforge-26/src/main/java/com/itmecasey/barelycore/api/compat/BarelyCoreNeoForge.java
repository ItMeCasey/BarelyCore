package com.itmecasey.barelycore.api.compat;

import java.util.Objects;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/**
 * NeoForge only: views a mod's own resource handler as a BarelyCore storage. Each transfer runs in its own transaction,
 * or nests inside the one the caller already has open.
 */
public final class BarelyCoreNeoForge {
    private BarelyCoreNeoForge() {}

    public static BarelyCoreItemStorage items(ResourceHandler<ItemResource> handler) {
        Objects.requireNonNull(handler, "handler");
        return new BarelyCoreItemStorage() {
            @Override
            public int size() {
                return handler.size();
            }

            @Override
            public ItemStack getStack(int slot) {
                ItemResource resource = handler.getResource(slot);
                return resource.isEmpty() ? ItemStack.EMPTY : resource.toStack(handler.getAmountAsInt(slot));
            }

            @Override
            public ItemStack insert(ItemStack stack, boolean simulate) {
                Objects.requireNonNull(stack, "stack");
                if (stack.isEmpty()) return ItemStack.EMPTY;
                try (Transaction transaction = open()) {
                    int inserted = handler.insert(ItemResource.of(stack), stack.getCount(), transaction);
                    if (!simulate && inserted > 0) transaction.commit();
                    return inserted >= stack.getCount() ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - inserted);
                }
            }

            @Override
            public ItemStack insertSlot(int slot, ItemStack stack, boolean simulate) {
                Objects.requireNonNull(stack, "stack");
                if (stack.isEmpty()) return ItemStack.EMPTY;
                try (Transaction transaction = open()) {
                    int inserted = handler.insert(slot, ItemResource.of(stack), stack.getCount(), transaction);
                    if (!simulate && inserted > 0) transaction.commit();
                    return inserted >= stack.getCount() ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - inserted);
                }
            }

            @Override
            public ItemStack extract(int slot, int amount, boolean simulate) {
                if (amount <= 0) return ItemStack.EMPTY;
                ItemResource resource = handler.getResource(slot);
                if (resource.isEmpty()) return ItemStack.EMPTY;
                try (Transaction transaction = open()) {
                    int extracted = handler.extract(slot, resource, amount, transaction);
                    if (!simulate && extracted > 0) transaction.commit();
                    return extracted <= 0 ? ItemStack.EMPTY : resource.toStack(extracted);
                }
            }
        };
    }

    public static BarelyCoreFluidStorage fluids(ResourceHandler<FluidResource> handler) {
        Objects.requireNonNull(handler, "handler");
        return new BarelyCoreFluidStorage() {
            @Override
            public int size() {
                return handler.size();
            }

            @Override
            public int capacity(int tank) {
                return handler.getCapacityAsInt(tank, handler.getResource(tank));
            }

            @Override
            public BarelyCoreFluidStack getStack(int tank) {
                return stack(handler.getResource(tank), handler.getAmountAsInt(tank));
            }

            @Override
            public int insert(BarelyCoreFluidStack stack, boolean simulate) {
                Objects.requireNonNull(stack, "stack");
                if (stack.isEmpty()) return 0;
                try (Transaction transaction = open()) {
                    int inserted = handler.insert(FluidResource.of(stack.fluid(), stack.components()), stack.amount(), transaction);
                    if (!simulate && inserted > 0) transaction.commit();
                    return inserted;
                }
            }

            @Override
            public BarelyCoreFluidStack extract(int tank, int amount, boolean simulate) {
                if (amount <= 0) return BarelyCoreFluidStack.EMPTY;
                FluidResource resource = handler.getResource(tank);
                if (resource.isEmpty()) return BarelyCoreFluidStack.EMPTY;
                try (Transaction transaction = open()) {
                    int extracted = handler.extract(tank, resource, amount, transaction);
                    if (!simulate && extracted > 0) transaction.commit();
                    return stack(resource, extracted);
                }
            }
        };
    }

    public static BarelyCoreEnergyStorage energy(EnergyHandler handler) {
        Objects.requireNonNull(handler, "handler");
        return new BarelyCoreEnergyStorage() {
            @Override
            public int amount() {
                return handler.getAmountAsInt();
            }

            @Override
            public int capacity() {
                return handler.getCapacityAsInt();
            }

            @Override
            public int insert(int amount, boolean simulate) {
                if (amount <= 0) return 0;
                try (Transaction transaction = open()) {
                    int inserted = handler.insert(amount, transaction);
                    if (!simulate && inserted > 0) transaction.commit();
                    return inserted;
                }
            }

            @Override
            public int extract(int amount, boolean simulate) {
                if (amount <= 0) return 0;
                try (Transaction transaction = open()) {
                    int extracted = handler.extract(amount, transaction);
                    if (!simulate && extracted > 0) transaction.commit();
                    return extracted;
                }
            }
        };
    }

    private static BarelyCoreFluidStack stack(FluidResource resource, int amount) {
        return resource.isEmpty() || amount <= 0 ? BarelyCoreFluidStack.EMPTY
                : new BarelyCoreFluidStack(resource.getFluid(), resource.getComponentsPatch(), amount);
    }

    @SuppressWarnings("deprecation") // the callers of this storage pass no transaction, which is what the call is for
    private static Transaction open() {
        TransactionContext parent = Transaction.getCurrentOpenedTransaction();
        return parent == null ? Transaction.openRoot() : Transaction.open(parent);
    }
}
