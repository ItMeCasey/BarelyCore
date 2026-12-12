package com.itmecasey.barelycore.internal;

import com.itmecasey.barelycore.api.client.screen.GhostTarget;
import com.itmecasey.barelycore.api.client.screen.SidePanelHost;
import com.itmecasey.barelycore.api.layout.Rect;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;

/** What every recipe viewer plugin needs from a screen, kept free of viewer classes. */
public final class ViewerDrops {
    private ViewerDrops() {
    }

    public static List<Rect> areas(Object screen) {
        return screen instanceof SidePanelHost host ? host.extraAreas() : List.of();
    }

    /** The places on a screen that take this ingredient: an item stack, a fluid or a loader's fluid stack. */
    public static List<GhostTarget> targets(Object screen, Object ingredient) {
        if (!(screen instanceof SidePanelHost host)) {
            return List.of();
        }
        Object value = plain(ingredient);
        return host.ghostTargets().stream()
                .filter(target -> value instanceof ItemStack stack ? target.acceptsGhost(stack)
                        : value instanceof Fluid fluid && target.acceptsFluid(fluid))
                .toList();
    }

    public static void drop(GhostTarget target, Object ingredient) {
        Object value = plain(ingredient);
        if (value instanceof ItemStack stack) {
            target.acceptGhost(stack);
        } else if (value instanceof Fluid fluid) {
            target.acceptFluid(fluid);
        }
    }

    private static Object call(Object target, String method) {
        try {
            return target.getClass().getMethod(method).invoke(target);
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    /** Loaders and viewers each have their own fluid stack class; all of them answer {@code getFluid()}. */
    private static Object plain(Object ingredient) {
        if (ingredient == null || ingredient instanceof ItemStack || ingredient instanceof Fluid) {
            return ingredient;
        }
        Object fluid = call(ingredient, "getFluid");
        if (fluid != null) {
            return fluid;
        }
        Object variant = call(ingredient, "getFluidVariant");
        return variant == null ? null : call(variant, "getFluid");
    }
}
