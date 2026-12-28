package com.itmecasey.barelycore.api.viewer;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Loader-neutral registry for recipe viewer metadata (info pages, custom categories, ghost drops).
 * Mods register their entries once; viewer adapters (BEI, JEI, REI, EMI) consume them without
 * requiring each mod to maintain four separate plugin implementations.
 */
public final class BarelyCoreViewers {
    private static final List<ViewerInfo> INFOS = new CopyOnWriteArrayList<>();

    private BarelyCoreViewers() {
    }

    /** Registers an info page describing one or more item/fluid ids (in {@code namespace:path} form). */
    public static void info(ViewerInfo entry) {
        INFOS.add(Objects.requireNonNull(entry, "entry"));
    }

    /** Convenience overload for a single item id and one or more translation keys. */
    public static void itemInfo(String itemId, String... descriptionKeys) {
        info(new ViewerInfo(List.of(Objects.requireNonNull(itemId, "itemId")), List.of(descriptionKeys)));
    }

    /** Returns an unmodifiable snapshot of all registered info pages. */
    public static List<ViewerInfo> infos() {
        return Collections.unmodifiableList(INFOS);
    }

    /** Removes all registered entries (intended for tests and reloads). */
    public static void clear() {
        INFOS.clear();
    }
}
