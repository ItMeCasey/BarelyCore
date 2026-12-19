package com.itmecasey.barelycore.fabric.platform;

import com.itmecasey.barelycore.api.compat.BarelyCoreEnergyStorage;
import com.itmecasey.barelycore.api.compat.BarelyCoreFluidStack;
import com.itmecasey.barelycore.api.compat.BarelyCoreFluidStorage;
import com.itmecasey.barelycore.api.storage.BarelyCoreBattery;
import com.itmecasey.barelycore.api.storage.BarelyCoreTank;
import com.itmecasey.barelycore.internal.HeldComponents;
import java.util.Iterator;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.IntStream;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import team.reborn.energy.api.EnergyStorage;

/** Core's tank, battery and item storage seen as Fabric transfer storages. */
final class FabricStorageViews {
    /** Fabric counts 81000 droplets to a bucket; the BarelyCore API counts 1000 millibuckets. */
    static final long DROPLETS = 81;

    private FabricStorageViews() {}

    static int millibuckets(long droplets) {
        return (int) Math.min(Integer.MAX_VALUE, droplets / DROPLETS);
    }

    static FluidVariant variant(BarelyCoreFluidStack stack) {
        return stack.isEmpty() ? FluidVariant.blank() : FluidVariant.of(stack.fluid(), stack.components());
    }

    static final class Tank extends SnapshotParticipant<BarelyCoreFluidStack>
            implements SingleSlotStorage<FluidVariant> {
        private final BarelyCoreTank tank;

        Tank(BarelyCoreTank tank) {
            this.tank = tank;
        }

        @Override
        protected BarelyCoreFluidStack createSnapshot() {
            return tank.getStack(0);
        }

        @Override
        protected void readSnapshot(BarelyCoreFluidStack snapshot) {
            tank.set(snapshot);
        }

        @Override
        public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            int amount = millibuckets(maxAmount);
            if (resource.isBlank() || amount <= 0) return 0;
            updateSnapshots(transaction);
            return tank.insert(new BarelyCoreFluidStack(resource.getFluid(), resource.getComponentsPatch(), amount),
                    false) * DROPLETS;
        }

        @Override
        public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            int amount = millibuckets(maxAmount);
            if (amount <= 0 || !resource.equals(getResource())) return 0;
            updateSnapshots(transaction);
            return tank.extract(0, amount, false).amount() * DROPLETS;
        }

        @Override
        public boolean isResourceBlank() {
            return tank.getStack(0).isEmpty();
        }

        @Override
        public FluidVariant getResource() {
            return variant(tank.getStack(0));
        }

        @Override
        public long getAmount() {
            return tank.getStack(0).amount() * DROPLETS;
        }

        @Override
        public long getCapacity() {
            return tank.capacity() * DROPLETS;
        }
    }

    static final class Battery extends SnapshotParticipant<Integer> implements EnergyStorage {
        private final BarelyCoreBattery battery;

        Battery(BarelyCoreBattery battery) {
            this.battery = battery;
        }

        @Override
        protected Integer createSnapshot() {
            return battery.amount();
        }

        @Override
        protected void readSnapshot(Integer snapshot) {
            battery.set(snapshot);
        }

        @Override
        public long insert(long maxAmount, TransactionContext transaction) {
            if (maxAmount <= 0) return 0;
            updateSnapshots(transaction);
            return battery.insert((int) Math.min(Integer.MAX_VALUE, maxAmount), false);
        }

        @Override
        public long extract(long maxAmount, TransactionContext transaction) {
            if (maxAmount <= 0) return 0;
            updateSnapshots(transaction);
            return battery.extract((int) Math.min(Integer.MAX_VALUE, maxAmount), false);
        }

        @Override
        public long getAmount() {
            return battery.amount();
        }

        @Override
        public long getCapacity() {
            return battery.capacity();
        }
    }

    /** Swaps one item of the context for a changed copy; the context undoes it if the transfer is cancelled. */
    private static boolean change(ContainerItemContext context, Consumer<ItemStack> edit, TransactionContext transaction) {
        ItemStack stack = context.getItemVariant().toStack(1);
        edit.accept(stack);
        return context.exchange(ItemVariant.of(stack), 1, transaction) == 1;
    }

    static final class HeldEnergy implements EnergyStorage {
        private final ContainerItemContext context;
        private final Item item;
        private final int capacity;
        private final int maxInsert;
        private final int maxExtract;

        HeldEnergy(ContainerItemContext context, int capacity, int maxInsert, int maxExtract) {
            this.context = context;
            this.item = context.getItemVariant().getItem();
            this.capacity = capacity;
            this.maxInsert = maxInsert;
            this.maxExtract = maxExtract;
        }

        private int stored() {
            return context.getItemVariant().isOf(item)
                    ? context.getItemVariant().toStack(1).getOrDefault(HeldComponents.ENERGY.get(), 0) : 0;
        }

        private boolean store(int value, TransactionContext transaction) {
            return context.getItemVariant().isOf(item) && change(context, stack -> {
                if (value <= 0) stack.remove(HeldComponents.ENERGY.get());
                else stack.set(HeldComponents.ENERGY.get(), value);
            }, transaction);
        }

        @Override
        public long insert(long wanted, TransactionContext transaction) {
            int current = stored();
            int accepted = (int) Math.max(0, Math.min(wanted, Math.min(maxInsert, capacity - current)));
            return accepted > 0 && store(current + accepted, transaction) ? accepted : 0;
        }

        @Override
        public long extract(long wanted, TransactionContext transaction) {
            int current = stored();
            int taken = (int) Math.max(0, Math.min(wanted, Math.min(maxExtract, current)));
            return taken > 0 && store(current - taken, transaction) ? taken : 0;
        }

        @Override
        public long getAmount() {
            return stored() * context.getAmount();
        }

        @Override
        public long getCapacity() {
            return capacity * context.getAmount();
        }
    }

    static final class HeldFluid implements SingleSlotStorage<FluidVariant> {
        private final ContainerItemContext context;
        private final Item item;
        private final int capacity;

        HeldFluid(ContainerItemContext context, int capacity) {
            this.context = context;
            this.item = context.getItemVariant().getItem();
            this.capacity = capacity;
        }

        private BarelyCoreFluidStack stored() {
            return context.getItemVariant().isOf(item) ? context.getItemVariant().toStack(1)
                    .getOrDefault(HeldComponents.FLUID.get(), BarelyCoreFluidStack.EMPTY) : BarelyCoreFluidStack.EMPTY;
        }

        private boolean store(BarelyCoreFluidStack value, TransactionContext transaction) {
            return context.getItemVariant().isOf(item) && change(context, stack -> {
                if (value.isEmpty()) stack.remove(HeldComponents.FLUID.get());
                else stack.set(HeldComponents.FLUID.get(), value);
            }, transaction);
        }

        @Override
        public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            var current = stored();
            if (resource.isBlank() || (!current.isEmpty() && !variant(current).equals(resource))) return 0;
            int accepted = Math.min(millibuckets(maxAmount), capacity - current.amount());
            if (accepted <= 0) return 0;
            var next = new BarelyCoreFluidStack(resource.getFluid(), resource.getComponentsPatch(),
                    current.amount() + accepted);
            return store(next, transaction) ? accepted * DROPLETS : 0;
        }

        @Override
        public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            var current = stored();
            if (current.isEmpty() || !variant(current).equals(resource)) return 0;
            int taken = Math.min(millibuckets(maxAmount), current.amount());
            if (taken <= 0) return 0;
            var next = new BarelyCoreFluidStack(current.fluid(), current.components(), current.amount() - taken);
            return store(next, transaction) ? taken * DROPLETS : 0;
        }

        @Override
        public boolean isResourceBlank() {
            return stored().isEmpty();
        }

        @Override
        public FluidVariant getResource() {
            return variant(stored());
        }

        @Override
        public long getAmount() {
            return stored().amount() * DROPLETS;
        }

        @Override
        public long getCapacity() {
            return capacity * DROPLETS;
        }
    }

    static final class FluidStorageView implements Storage<FluidVariant> {
        private final BarelyCoreFluidStorage storage;
        private final List<StorageView<FluidVariant>> views;

        FluidStorageView(BarelyCoreFluidStorage storage) {
            this.storage = storage;
            this.views = IntStream.range(0, storage.size())
                    .<StorageView<FluidVariant>>mapToObj(TankView::new)
                    .toList();
        }

        @Override
        public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            int amount = millibuckets(maxAmount);
            if (resource.isBlank() || amount <= 0) return 0;
            int simulated = storage.insert(
                    new BarelyCoreFluidStack(resource.getFluid(), resource.getComponentsPatch(), amount), true);
            if (simulated <= 0) return 0;
            var committed = new BarelyCoreFluidStack(resource.getFluid(), resource.getComponentsPatch(), simulated);
            transaction.addOuterCloseCallback(result -> {
                if (result.wasCommitted()) storage.insert(committed, false);
            });
            return simulated * DROPLETS;
        }

        @Override
        public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            int amount = millibuckets(maxAmount);
            if (resource.isBlank() || amount <= 0) return 0;
            for (int i = 0; i < storage.size(); i++) {
                var current = storage.getStack(i);
                if (!current.isEmpty() && variant(current).equals(resource)) {
                    var simulated = storage.extract(i, amount, true);
                    if (!simulated.isEmpty()) {
                        int slot = i;
                        int taken = simulated.amount();
                        transaction.addOuterCloseCallback(result -> {
                            if (result.wasCommitted()) storage.extract(slot, taken, false);
                        });
                        return taken * DROPLETS;
                    }
                }
            }
            return 0;
        }

        @Override
        public Iterator<StorageView<FluidVariant>> iterator() {
            return views.iterator();
        }

        private final class TankView implements StorageView<FluidVariant> {
            private final int index;

            TankView(int index) {
                this.index = index;
            }

            @Override
            public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
                int amount = millibuckets(maxAmount);
                if (amount <= 0 || !resource.equals(getResource())) return 0;
                var simulated = storage.extract(index, amount, true);
                if (simulated.isEmpty()) return 0;
                int taken = simulated.amount();
                transaction.addOuterCloseCallback(result -> {
                    if (result.wasCommitted()) storage.extract(index, taken, false);
                });
                return taken * DROPLETS;
            }

            @Override
            public boolean isResourceBlank() {
                return storage.getStack(index).isEmpty();
            }

            @Override
            public FluidVariant getResource() {
                return variant(storage.getStack(index));
            }

            @Override
            public long getAmount() {
                return storage.getStack(index).amount() * DROPLETS;
            }

            @Override
            public long getCapacity() {
                int known = storage.capacity(index);
                if (known >= 0) return known * DROPLETS;
                var current = storage.getStack(index);
                if (current.isEmpty()) return Integer.MAX_VALUE * DROPLETS;
                int space = storage.insert(
                        new BarelyCoreFluidStack(current.fluid(), current.components(), Integer.MAX_VALUE), true);
                return Math.min(Integer.MAX_VALUE, (long) current.amount() + space) * DROPLETS;
            }
        }
    }

    static final class EnergyStorageView implements EnergyStorage {
        private final BarelyCoreEnergyStorage storage;

        EnergyStorageView(BarelyCoreEnergyStorage storage) {
            this.storage = storage;
        }

        @Override
        public long insert(long maxAmount, TransactionContext transaction) {
            if (maxAmount <= 0) return 0;
            int simulated = storage.insert((int) Math.min(Integer.MAX_VALUE, maxAmount), true);
            if (simulated <= 0) return 0;
            transaction.addOuterCloseCallback(result -> {
                if (result.wasCommitted()) storage.insert(simulated, false);
            });
            return simulated;
        }

        @Override
        public long extract(long maxAmount, TransactionContext transaction) {
            if (maxAmount <= 0) return 0;
            int simulated = storage.extract((int) Math.min(Integer.MAX_VALUE, maxAmount), true);
            if (simulated <= 0) return 0;
            transaction.addOuterCloseCallback(result -> {
                if (result.wasCommitted()) storage.extract(simulated, false);
            });
            return simulated;
        }

        @Override
        public long getAmount() {
            return storage.amount();
        }

        @Override
        public long getCapacity() {
            return storage.capacity();
        }
    }
}
