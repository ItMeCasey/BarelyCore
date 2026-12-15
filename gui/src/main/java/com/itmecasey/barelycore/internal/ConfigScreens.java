package com.itmecasey.barelycore.internal;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import net.minecraft.client.gui.screens.Screen;

/** The config screens mods asked for, by mod ID, for a loader whose mod list asks us for them (Mod Menu on Fabric). */
public final class ConfigScreens {
    private static final Map<String, Function<Screen, Screen>> FACTORIES = new ConcurrentHashMap<>();

    private ConfigScreens() {}

    public static void add(String modId, Function<Screen, Screen> factory) {
        FACTORIES.put(modId, factory);
    }

    public static Map<String, Function<Screen, Screen>> all() {
        return Map.copyOf(FACTORIES);
    }
}
