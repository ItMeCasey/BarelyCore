package com.itmecasey.barelycore.api.compat;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.world.item.ItemStack;
import team.reborn.energy.api.EnergyStorage;

/**
 * Fabric only: views a mod's own transfer storage as a BarelyCore storage. Each transfer runs in its own transaction,
 * or nests inside the one the caller already has open. Fluid moves only in whole millibuckets.
 */
public final class BarelyCoreFabric {
    private static final long DROPLETS = 81;

    private BarelyCoreFabric() {}

    public static BarelyCoreItemStorage items(Storage<ItemVariant> storage) {
        Objects.requireNonNull(storage, "storage");
        return new BarelyCoreItemStorage() {
            @Override
            public int size() {
                return views(storage).size();
            }

            @Override
            public ItemStack getStack(int slot) {
                var view = views(storage).get(slot);
                return view.isResourceBlank() || view.getAmount() <= 0 ? ItemStack.EMPTY
                        : view.getResource().toStack((int) Math.min(Integer.MAX_VALUE, view.getAmount()));
            }

            @Override
            public ItemStack insert(ItemStack stack, boolean simulate) {
                Objects.requireNonNull(stack, "stack");
                if (stack.isEmpty()) return ItemStack.EMPTY;
                try (Transaction transaction = open()) {
                    long inserted = storage.insert(ItemVariant.of(stack), stack.getCount(), transaction);
                    if (!simulate && inserted > 0) transaction.commit();
                    return inserted >= stack.getCount() ? ItemStack.EMPTY
                            : com.itmecasey.barelycore.internal.Stacks.withCount(stack, stack.getCount() - (int) inserted);
                }
            }

            @Override
            public ItemStack insertSlot(int slot, ItemStack stack, boolean simulate) {
                Objects.requireNonNull(stack, "stack");
                if (stack.isEmpty()) return ItemStack.EMPTY;
                // A view that cannot take items has no insert; only slotted storages do.
                if (!(views(storage).get(slot) instanceof SingleSlotStorage<?> target)) return stack.copy();
                @SuppressWarnings("unchecked")
                var single = (SingleSlotStorage<ItemVariant>) target;
                try (Transaction transaction = open()) {
                    long inserted = single.insert(ItemVariant.of(stack), stack.getCount(), transaction);
                    if (!simulate && inserted > 0) transaction.commit();
                    return inserted >= stack.getCount() ? ItemStack.EMPTY
                            : com.itmecasey.barelycore.internal.Stacks.withCount(stack, stack.getCount() - (int) inserted);
                }
            }

            @Override
            public ItemStack extract(int slot, int amount, boolean simulate) {
                if (amount <= 0) return ItemStack.EMPTY;
                var view = views(storage).get(slot);
                if (view.isResourceBlank()) return ItemStack.EMPTY;
                ItemVariant resource = view.getResource();
                try (Transaction transaction = open()) {
                    long extracted = view.extract(resource, amount, transaction);
                    if (!simulate && extracted > 0) transaction.commit();
                    return extracted <= 0 ? ItemStack.EMPTY : resource.toStack((int) extracted);
                }
            }
        };
    }

    public static BarelyCoreFluidStorage fluids(Storage<FluidVariant> storage) {
        Objects.requireNonNull(storage, "storage");
        return new BarelyCoreFluidStorage() {
            @Override
            public int size() {
                return views(storage).size();
            }

            @Override
            public int capacity(int tank) {
                return (int) Math.min(Integer.MAX_VALUE, views(storage).get(tank).getCapacity() / DROPLETS);
            }

            @Override
            public BarelyCoreFluidStack getStack(int tank) {
                var view = views(storage).get(tank);
                return view.isResourceBlank() ? BarelyCoreFluidStack.EMPTY : stack(view.getResource(), view.getAmount());
            }

            @Override
            public int insert(BarelyCoreFluidStack offer, boolean simulate) {
                Objects.requireNonNull(offer, "stack");
                if (offer.isEmpty()) return 0;
                var resource = FluidVariant.of(offer.fluid(), offer.tag());
                long wanted = offer.amount() * DROPLETS;
                // A storage may accept part of a millibucket; ask again for the whole part only.
                for (int attempt = 0; attempt < 2 && wanted > 0; attempt++) {
                    try (Transaction transaction = open()) {
                        long inserted = storage.insert(resource, wanted, transaction);
                        if (inserted % DROPLETS == 0) {
                            if (!simulate && inserted > 0) transaction.commit();
                            return (int) (inserted / DROPLETS);
                        }
                        wanted = inserted / DROPLETS * DROPLETS;
                    }
                }
                return 0;
            }

            @Override
            public BarelyCoreFluidStack extract(int tank, int amount, boolean simulate) {
                if (amount <= 0) return BarelyCoreFluidStack.EMPTY;
                var view = views(storage).get(tank);
                if (view.isResourceBlank()) return BarelyCoreFluidStack.EMPTY;
                FluidVariant resource = view.getResource();
                long wanted = amount * DROPLETS;
                for (int attempt = 0; attempt < 2 && wanted > 0; attempt++) {
                    try (Transaction transaction = open()) {
                        long extracted = view.extract(resource, wanted, transaction);
                        if (extracted % DROPLETS == 0) {
                            if (!simulate && extracted > 0) transaction.commit();
                            return stack(resource, extracted);
                        }
                        wanted = extracted / DROPLETS * DROPLETS;
                    }
                }
                return BarelyCoreFluidStack.EMPTY;
            }
        };
    }

    public static BarelyCoreEnergyStorage energy(EnergyStorage storage) {
        Objects.requireNonNull(storage, "storage");
        return new BarelyCoreEnergyStorage() {
            @Override
            public int amount() {
                return (int) Math.min(Integer.MAX_VALUE, storage.getAmount());
            }

            @Override
            public int capacity() {
                return (int) Math.min(Integer.MAX_VALUE, storage.getCapacity());
            }

            @Override
            public int insert(int amount, boolean simulate) {
                if (amount <= 0) return 0;
                try (Transaction transaction = open()) {
                    long inserted = storage.insert(amount, transaction);
                    if (!simulate && inserted > 0) transaction.commit();
                    return (int) inserted;
                }
            }

            @Override
            public int extract(int amount, boolean simulate) {
                if (amount <= 0) return 0;
                try (Transaction transaction = open()) {
                    long extracted = storage.extract(amount, transaction);
                    if (!simulate && extracted > 0) transaction.commit();
                    return (int) extracted;
                }
            }
        };
    }

    private static BarelyCoreFluidStack stack(FluidVariant resource, long droplets) {
        int amount = (int) Math.min(Integer.MAX_VALUE, droplets / DROPLETS);
        return resource.isBlank() || amount <= 0 ? BarelyCoreFluidStack.EMPTY
                : new BarelyCoreFluidStack(resource.getFluid(), resource.copyOrCreateNbt(), amount);
    }

    private static <T> List<StorageView<T>> views(Storage<T> storage) {
        List<StorageView<T>> views = new ArrayList<>();
        storage.iterator().forEachRemaining(views::add);
        return views;
    }

    /** Joins a transaction the caller may already have open. Fabric offers only this call for code that takes no transaction. */
    @SuppressWarnings("deprecation")
    private static Transaction open() {
        return Transaction.openNested(Transaction.getCurrentUnsafe());
    }
}
