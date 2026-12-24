package com.itmecasey.barelycore.internal;

import com.itmecasey.barelycore.api.event.BarelyCoreEvents;
import com.itmecasey.barelycore.internal.compat.FloraCompat;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;

/**
 * The items mods made compostable. Up to 26.2 the game keeps the chances in a map, filled when a server starts, after its data
 * reloads and when a client joins; later versions keep them on the item, see ItemComponentsMixin.
 */
public final class Compostables {
    private static final Map<Supplier<? extends ItemLike>, Float> CHANCES = new ConcurrentHashMap<>();
    private static final AtomicBoolean HOOKED = new AtomicBoolean();

    private Compostables() {
    }

    public static void add(Supplier<? extends ItemLike> item, float chance) {
        CHANCES.put(item, chance);
        if (FloraCompat.COMPOST_MAP && HOOKED.compareAndSet(false, true)) {
            BarelyCoreEvents.serverStarted(server -> apply());
            BarelyCoreEvents.datapackSync((player, joined) -> apply());
            Events.CLIENT_JOIN.add(Compostables::apply); // a client on a server predicts the click with its own list
        }
    }

    public static void forEach(BiConsumer<Item, Float> action) {
        CHANCES.forEach((item, chance) -> action.accept(item.get().asItem(), chance));
    }

    private static void apply() {
        forEach((item, chance) -> FloraCompat.registerCompostable(item, chance));
    }
}
