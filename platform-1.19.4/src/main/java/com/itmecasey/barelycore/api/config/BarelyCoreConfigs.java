package com.itmecasey.barelycore.api.config;

import com.itmecasey.barelycore.internal.config.ConfigRegistry;
import com.itmecasey.barelycore.internal.platform.Platform;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Config files defined once and backed by each loader's own config system. Define the values and call
 * {@link Builder#register()} while the mod is being constructed; read them only after the file has loaded.
 */
public final class BarelyCoreConfigs {
    private BarelyCoreConfigs() {}

    /** Where a config file applies: this install, this client, or both sides with the server's values sent to clients. */
    public enum Side { LOCAL, CLIENT, SYNCED }

    public interface Builder {
        /** A comment for the next value or section. */
        Builder comment(String comment);

        /** The translation key of the next value, for loaders with an in-game config screen. */
        Builder translation(String key);

        /** Starts a section; end it with {@link #pop()}. */
        Builder push(String section);

        Builder pop();

        Supplier<Boolean> define(String name, boolean defaultValue);

        Supplier<Integer> define(String name, int defaultValue, int min, int max);

        Supplier<Double> define(String name, double defaultValue, double min, double max);

        Supplier<String> define(String name, String defaultValue);

        <E extends Enum<E>> Supplier<E> define(String name, E defaultValue);

        /** A string that must pass the check; a value in the file that fails it is replaced by the default. */
        Supplier<String> define(String name, String defaultValue, Predicate<String> valid);

        /** A list of strings, empty lists included. */
        Supplier<List<String>> define(String name, List<String> defaultValue);

        /** Runs when the file first loads and again each time it is reloaded. */
        Builder onChange(Runnable listener);

        void register();
    }

    /**
     * The values a mod has registered, in the order it defined them, for building a screen. Empty before the mod has
     * called {@link Builder#register()}.
     */
    public static List<ConfigEntry> entries(String modId) {
        return ConfigRegistry.entries(Objects.requireNonNull(modId, "modId"));
    }

    public static Builder builder(String modId, Side side, String fileName) {
        return Platform.get().config(Objects.requireNonNull(modId, "modId"), Objects.requireNonNull(side, "side"),
                Objects.requireNonNull(fileName, "fileName"));
    }
}
