package com.itmecasey.barelycore.api.storage;

import com.itmecasey.barelycore.api.compat.BarelyCoreFluidStack;
import com.itmecasey.barelycore.api.compat.BarelyCoreFluidStorage;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * A single fluid tank a block owns and can offer to pipes with {@link BarelyCoreStorages#exposeFluids}. Amounts are
 * millibuckets. {@code onChange} runs after every change, including the undoing of a cancelled transfer.
 */
public final class BarelyCoreTank implements BarelyCoreFluidStorage {
    private final int capacity;
    private final Predicate<Fluid> accepts;
    private final Runnable onChange;
    private BarelyCoreFluidStack stack = BarelyCoreFluidStack.EMPTY;
    private Object view;

    public BarelyCoreTank(int capacity, Runnable onChange) {
        this(capacity, fluid -> true, onChange);
    }

    public BarelyCoreTank(int capacity, Predicate<Fluid> accepts, Runnable onChange) {
        if (capacity <= 0) throw new IllegalArgumentException("Capacity must be positive");
        this.capacity = capacity;
        this.accepts = Objects.requireNonNull(accepts, "accepts");
        this.onChange = Objects.requireNonNull(onChange, "onChange");
    }

    public int capacity() {
        return capacity;
    }

    @Override
    public int capacity(int tank) {
        Objects.checkIndex(tank, 1);
        return capacity;
    }

    public boolean accepts(Fluid fluid) {
        return fluid != Fluids.EMPTY && accepts.test(fluid);
    }

    @Override
    public int size() {
        return 1;
    }

    @Override
    public BarelyCoreFluidStack getStack(int tank) {
        Objects.checkIndex(tank, 1);
        return stack;
    }

    /** Replaces the contents, ignoring the filter; an amount over capacity is cut down to it. */
    public void set(BarelyCoreFluidStack value) {
        Objects.requireNonNull(value, "value");
        stack = value.isEmpty() ? BarelyCoreFluidStack.EMPTY
                : new BarelyCoreFluidStack(value.fluid(), value.components(), Math.min(value.amount(), capacity));
        onChange.run();
    }

    @Override
    public int insert(BarelyCoreFluidStack offer, boolean simulate) {
        Objects.requireNonNull(offer, "offer");
        if (offer.isEmpty() || !accepts(offer.fluid())) return 0;
        if (!stack.isEmpty() && (stack.fluid() != offer.fluid() || !stack.components().equals(offer.components()))) return 0;
        int accepted = Math.min(offer.amount(), capacity - stack.amount());
        if (accepted > 0 && !simulate) {
            set(new BarelyCoreFluidStack(offer.fluid(), offer.components(), stack.amount() + accepted));
        }
        return accepted;
    }

    @Override
    public BarelyCoreFluidStack extract(int tank, int amount, boolean simulate) {
        Objects.checkIndex(tank, 1);
        if (amount <= 0 || stack.isEmpty()) return BarelyCoreFluidStack.EMPTY;
        int taken = Math.min(amount, stack.amount());
        var result = new BarelyCoreFluidStack(stack.fluid(), stack.components(), taken);
        if (!simulate) set(new BarelyCoreFluidStack(stack.fluid(), stack.components(), stack.amount() - taken));
        return result;
    }

    public void save(ValueOutput output, String key) {
        if (stack.isEmpty()) return;
        var child = output.child(key);
        child.store("fluid", BuiltInRegistries.FLUID.byNameCodec(), stack.fluid());
        child.store("components", DataComponentPatch.CODEC, stack.components());
        child.putInt("amount", stack.amount());
    }

    /** Reads what {@link #save} wrote without running {@code onChange}. */
    public void load(ValueInput input, String key) {
        var child = input.childOrEmpty(key);
        Fluid fluid = child.read("fluid", BuiltInRegistries.FLUID.byNameCodec()).orElse(Fluids.EMPTY);
        int amount = Math.max(0, Math.min(capacity, child.getIntOr("amount", 0)));
        stack = fluid == Fluids.EMPTY || amount == 0 ? BarelyCoreFluidStack.EMPTY : new BarelyCoreFluidStack(fluid,
                child.read("components", DataComponentPatch.CODEC).orElse(DataComponentPatch.EMPTY), amount);
    }

    /** For Barely Core's loader layer: the one loader-side view of this tank, so cancelled transfers roll back correctly. */
    @SuppressWarnings("unchecked")
    public synchronized <V> V view(Function<BarelyCoreTank, V> factory) {
        if (view == null) view = factory.apply(this);
        return (V) view;
    }
}
