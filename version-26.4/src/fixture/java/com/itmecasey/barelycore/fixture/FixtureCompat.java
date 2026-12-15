package com.itmecasey.barelycore.fixture;

import net.minecraft.world.Container;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;

/** What the consumer mod does differently on this Minecraft version. */
final class FixtureCompat {
    private FixtureCompat() {
    }

    static Slot slot(Container container, int index) {
        return new Slot(container, index, 0, 0, Slot.Section.CONTAINER);
    }

    static FluidState flowing(FlowingFluid fluid) {
        return fluid.getFlowing(4);
    }
}
