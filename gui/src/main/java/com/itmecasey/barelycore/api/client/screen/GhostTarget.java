package com.itmecasey.barelycore.api.client.screen;

import com.itmecasey.barelycore.api.layout.Rect;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;

/** A place on a screen that a recipe viewer can drag a stack onto. */
public interface GhostTarget {
    /** Where it is, in screen pixels. */
    Rect ghostArea();

    boolean acceptsGhost(ItemStack stack);

    void acceptGhost(ItemStack stack);

    default boolean acceptsFluid(Fluid fluid) {
        return false;
    }

    default void acceptFluid(Fluid fluid) {
    }
}
