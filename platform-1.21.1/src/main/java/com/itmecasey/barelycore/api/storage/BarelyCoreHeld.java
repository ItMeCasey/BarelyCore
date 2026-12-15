package com.itmecasey.barelycore.api.storage;

import com.itmecasey.barelycore.api.compat.BarelyCoreFluidStack;
import com.itmecasey.barelycore.internal.HeldComponents;
import com.itmecasey.barelycore.internal.platform.Platform;
import java.util.Objects;
import java.util.function.Supplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Items that carry energy or fluid, such as batteries and tanks. Expose the item once, while the mod is being
 * constructed, and other mods' chargers and pipes can use it. The stored values live in Barely Core's data components,
 * so the owning mod reads and writes them here. Reading another item in a player's hand goes through
 * {@code BarelyCoreTransfers}.
 */
public final class BarelyCoreHeld {
    private BarelyCoreHeld() {}

    public static void exposeEnergy(Supplier<? extends Item> item, int capacity, int maxInsert, int maxExtract) {
        if (capacity <= 0 || maxInsert < 0 || maxExtract < 0) {
            throw new IllegalArgumentException("Capacity must be positive and limits must not be negative");
        }
        Platform.get().exposeHeldEnergy(Objects.requireNonNull(item, "item"), capacity, maxInsert, maxExtract);
    }

    public static void exposeFluid(Supplier<? extends Item> item, int capacity) {
        if (capacity <= 0) throw new IllegalArgumentException("Capacity must be positive");
        Platform.get().exposeHeldFluid(Objects.requireNonNull(item, "item"), capacity);
    }

    public static int energy(ItemStack stack) {
        return stack.getOrDefault(HeldComponents.ENERGY.get(), 0);
    }

    public static void setEnergy(ItemStack stack, int amount) {
        if (amount <= 0) stack.remove(HeldComponents.ENERGY.get());
        else stack.set(HeldComponents.ENERGY.get(), amount);
    }

    public static BarelyCoreFluidStack fluid(ItemStack stack) {
        return stack.getOrDefault(HeldComponents.FLUID.get(), BarelyCoreFluidStack.EMPTY);
    }

    public static void setFluid(ItemStack stack, BarelyCoreFluidStack fluid) {
        if (fluid.isEmpty()) stack.remove(HeldComponents.FLUID.get());
        else stack.set(HeldComponents.FLUID.get(), fluid);
    }
}
