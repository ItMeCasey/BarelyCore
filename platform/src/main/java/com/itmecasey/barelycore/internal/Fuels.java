package com.itmecasey.barelycore.internal;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;

/**
 * Furnace fuel items registered by mods. On Minecraft 26.3+ the game stores burn times on items via
 * {@code DataComponents.COOKING_FUEL}, injected in {@code ItemComponentsMixin}.
 */
public final class Fuels {
    private static final Map<Supplier<? extends ItemLike>, Integer> BURN_TICKS = new ConcurrentHashMap<>();

    private Fuels() {
    }

    public static void add(Supplier<? extends ItemLike> item, int ticks) {
        Objects.requireNonNull(item, "item");
        if (ticks <= 0) {
            throw new IllegalArgumentException("Fuel burn time must be positive: " + ticks);
        }
        BURN_TICKS.put(item, ticks);
    }

    public static void forEach(BiConsumer<Item, Integer> action) {
        BURN_TICKS.forEach((item, ticks) -> action.accept(item.get().asItem(), ticks));
    }
}
