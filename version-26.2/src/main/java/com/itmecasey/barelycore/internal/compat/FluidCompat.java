package com.itmecasey.barelycore.internal.compat;

import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;

/** Fluid states as this Minecraft version builds them. */
public final class FluidCompat {
    private FluidCompat() {
    }

    public static FluidState flowing(FlowingFluid fluid) {
        return fluid.getFlowing(4, false);
    }
}
