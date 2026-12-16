package com.itmecasey.barelycore.internal.config;

import com.itmecasey.barelycore.api.config.ConfigEntry;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Every config entry defined through {@code BarelyCoreConfigs}, by mod ID, in definition order. */
public final class ConfigRegistry {
    private static final Map<String, List<ConfigEntry>> BY_MOD = new LinkedHashMap<>();

    private static final Map<String, Boolean> SYNCED = new LinkedHashMap<>();

    private ConfigRegistry() {}

    static synchronized void markSynced(String modId, String file, boolean sharedFile) {
        SYNCED.put(modId + '\n' + file, sharedFile);
    }

    /** Whether the file is a {@code SYNCED} one. */
    public static synchronized boolean synced(String modId, String file) {
        return SYNCED.containsKey(modId + '\n' + file);
    }

    /** Whether worlds without a file of their own read this one from the config folder (NeoForge and Fabric). */
    public static synchronized boolean sharedFile(String modId, String file) {
        return SYNCED.getOrDefault(modId + '\n' + file, false);
    }

    static synchronized void add(String modId, List<ConfigEntry> entries) {
        BY_MOD.computeIfAbsent(modId, id -> new ArrayList<>()).addAll(entries);
    }

    public static synchronized List<ConfigEntry> entries(String modId) {
        return List.copyOf(BY_MOD.getOrDefault(modId, List.of()));
    }
}
