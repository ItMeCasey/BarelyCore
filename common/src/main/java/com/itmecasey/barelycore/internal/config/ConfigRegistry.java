package com.itmecasey.barelycore.internal.config;

import com.itmecasey.barelycore.api.config.ConfigEntry;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Every config entry defined through {@code BarelyCoreConfigs}, by mod ID, in definition order. */
public final class ConfigRegistry {
    private static final Map<String, List<ConfigEntry>> BY_MOD = new LinkedHashMap<>();

    private ConfigRegistry() {}

    static synchronized void add(String modId, List<ConfigEntry> entries) {
        BY_MOD.computeIfAbsent(modId, id -> new ArrayList<>()).addAll(entries);
    }

    public static synchronized List<ConfigEntry> entries(String modId) {
        return List.copyOf(BY_MOD.getOrDefault(modId, List.of()));
    }
}
