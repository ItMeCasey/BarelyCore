package com.itmecasey.barelycore.api.compat;

import java.util.Objects;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/** A fluid amount in millibuckets (1000 per bucket) on every loader, with the fluid's data components. */
public record BarelyCoreFluidStack(Fluid fluid, CompoundTag tag, int amount) {
    public static final BarelyCoreFluidStack EMPTY = new BarelyCoreFluidStack(Fluids.EMPTY, new CompoundTag(), 0);

    public BarelyCoreFluidStack {
        Objects.requireNonNull(fluid, "fluid");
        Objects.requireNonNull(tag, "tag");
        if (amount < 0) throw new IllegalArgumentException("Fluid amount must not be negative");
    }

    public BarelyCoreFluidStack(Fluid fluid, int amount) {
        this(fluid, new CompoundTag(), amount);
    }

    public boolean isEmpty() {
        return amount == 0 || fluid == Fluids.EMPTY;
    }
}
