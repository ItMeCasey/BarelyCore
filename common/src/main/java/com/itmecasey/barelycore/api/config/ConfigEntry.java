package com.itmecasey.barelycore.api.config;

import java.util.List;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * One value defined through {@code BarelyCoreConfigs}, as the config screen sees it. Read it with {@link #value()}
 * and change it with {@link #set(Object)}, which saves the file.
 */
public final class ConfigEntry {
    /** The kind of value, which says what {@link #value()} returns and {@link #set(Object)} takes. */
    public enum Kind {
        /** A {@link Boolean}. */
        BOOLEAN,
        /** An {@link Integer} between {@link #min()} and {@link #max()}. */
        INT,
        /** A {@link Double} between {@link #min()} and {@link #max()}. */
        DOUBLE,
        /** A {@link String}. */
        STRING,
        /** A {@link List} of {@link String}. */
        LIST,
        /** An enum constant; {@link #options()} lists their names. */
        ENUM
    }

    /** What the loader's config does for an entry: the file's state and how to save it. */
    public interface Backing {
        /** True once the file has loaded and values can be changed. */
        boolean loaded();

        /** Runs before a value is changed, while it still has its old value. */
        default void beforeChange() {
        }

        /** Writes the file. */
        void save();
    }

    private final String modId;
    private final String file;
    private final List<String> path;
    private final String name;
    private final String comment;
    private final String translationKey;
    private final Kind kind;
    private final Object defaultValue;
    private final Number min;
    private final Number max;
    private final List<String> options;
    private final Supplier<?> getter;
    private final Consumer<Object> setter;
    private final Predicate<Object> accepts;
    private final Backing backing;

    public ConfigEntry(String modId, String file, List<String> path, String name, String comment, String translationKey,
            Kind kind, Object defaultValue, Number min, Number max, List<String> options, Supplier<?> getter,
            Consumer<Object> setter, Predicate<Object> accepts, Backing backing) {
        this.modId = Objects.requireNonNull(modId, "modId");
        this.file = Objects.requireNonNull(file, "file");
        this.path = List.copyOf(path);
        this.name = Objects.requireNonNull(name, "name");
        this.comment = comment;
        this.translationKey = translationKey;
        this.kind = Objects.requireNonNull(kind, "kind");
        this.defaultValue = Objects.requireNonNull(defaultValue, "defaultValue");
        this.min = min;
        this.max = max;
        this.options = List.copyOf(options);
        this.getter = Objects.requireNonNull(getter, "getter");
        this.setter = Objects.requireNonNull(setter, "setter");
        this.accepts = Objects.requireNonNull(accepts, "accepts");
        this.backing = Objects.requireNonNull(backing, "backing");
    }

    public String modId() {
        return modId;
    }

    /** The config file's name, as given to {@code BarelyCoreConfigs.builder}. */
    public String file() {
        return file;
    }

    /** The sections the value sits in, outermost first; empty at the top. */
    public List<String> path() {
        return path;
    }

    public String name() {
        return name;
    }

    /** The comment given for the value, or null. */
    public String comment() {
        return comment;
    }

    /** The translation key given for the value, or null. */
    public String translationKey() {
        return translationKey;
    }

    public Kind kind() {
        return kind;
    }

    public Object defaultValue() {
        return defaultValue;
    }

    /** The lowest allowed number; null unless {@link #kind()} is {@code INT} or {@code DOUBLE}. */
    public Number min() {
        return min;
    }

    /** The highest allowed number; null unless {@link #kind()} is {@code INT} or {@code DOUBLE}. */
    public Number max() {
        return max;
    }

    /** The names of the enum constants, in order; empty unless {@link #kind()} is {@code ENUM}. */
    public List<String> options() {
        return options;
    }

    /** The current value. */
    public Object value() {
        return getter.get();
    }

    /** False while the file is not loaded, for example a synced config before a world is joined. */
    public boolean editable() {
        return backing.loaded();
    }

    /** Whether {@link #set(Object)} would take this value. An enum takes its constant or its name. */
    public boolean accepts(Object value) {
        return value != null && accepts.test(value);
    }

    /**
     * Changes the value and saves the file. Takes a {@link Boolean}, {@link Integer}, {@link Double} or {@link String};
     * an enum takes its constant or the constant's name.
     *
     * @throws IllegalArgumentException if the value is not allowed
     * @throws IllegalStateException if the file is not loaded
     */
    public void set(Object value) {
        if (!accepts(value)) {
            throw new IllegalArgumentException("Not allowed for " + name + ": " + value);
        }
        if (!editable()) {
            throw new IllegalStateException("Config " + file + " is not loaded");
        }
        backing.beforeChange();
        setter.accept(value);
        backing.save();
    }

    /** Puts the default value back and saves the file. */
    public void reset() {
        set(defaultValue);
    }

    @Override
    public String toString() {
        return modId + ":" + String.join(".", path) + (path.isEmpty() ? "" : ".") + name + "=" + value();
    }
}
