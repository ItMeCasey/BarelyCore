package com.itmecasey.barelycore.api.storage;

import com.itmecasey.barelycore.api.compat.BarelyCoreEnergyStorage;
import java.util.Objects;
import java.util.function.Function;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * An energy buffer a block owns and can offer to cables with {@link BarelyCoreStorages#exposeEnergy}. The insert and
 * extract limits apply to each call; a limit of zero closes that direction. {@code onChange} runs after every change.
 */
public final class BarelyCoreBattery implements BarelyCoreEnergyStorage {
    private final int capacity;
    private final int maxInsert;
    private final int maxExtract;
    private final Runnable onChange;
    private int amount;
    private Object view;

    public BarelyCoreBattery(int capacity, int maxInsert, int maxExtract, Runnable onChange) {
        if (capacity <= 0 || maxInsert < 0 || maxExtract < 0) {
            throw new IllegalArgumentException("Capacity must be positive and limits must not be negative");
        }
        this.capacity = capacity;
        this.maxInsert = maxInsert;
        this.maxExtract = maxExtract;
        this.onChange = Objects.requireNonNull(onChange, "onChange");
    }

    @Override
    public int amount() {
        return amount;
    }

    @Override
    public int capacity() {
        return capacity;
    }

    /** Sets the stored energy, ignoring the limits; used by the owning block, for example when a machine spends it. */
    public void set(int value) {
        amount = Math.max(0, Math.min(value, capacity));
        onChange.run();
    }

    @Override
    public int insert(int offered, boolean simulate) {
        int accepted = Math.max(0, Math.min(offered, Math.min(maxInsert, capacity - amount)));
        if (accepted > 0 && !simulate) set(amount + accepted);
        return accepted;
    }

    @Override
    public int extract(int wanted, boolean simulate) {
        int taken = Math.max(0, Math.min(wanted, Math.min(maxExtract, amount)));
        if (taken > 0 && !simulate) set(amount - taken);
        return taken;
    }

    public void save(ValueOutput output, String key) {
        output.putInt(key, amount);
    }

    /** Reads what {@link #save} wrote without running {@code onChange}. */
    public void load(ValueInput input, String key) {
        amount = Math.max(0, Math.min(capacity, input.getIntOr(key, 0)));
    }

    /** For Barely Core's loader layer: the one loader-side view of this battery, so cancelled transfers roll back. */
    @SuppressWarnings("unchecked")
    public synchronized <V> V view(Function<BarelyCoreBattery, V> factory) {
        if (view == null) view = factory.apply(this);
        return (V) view;
    }
}
