package com.itmecasey.barelycore.internal.config;

import com.itmecasey.barelycore.api.config.ConfigEntry;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * What each loader's config builder keeps while a mod defines values: the comments, translation keys and sections
 * around each one, and how to read and write it. {@link #finish} hands the entries to {@link ConfigRegistry}.
 */
public final class ConfigRecorder {
    private final String modId;
    private final String file;
    private final List<String> path = new ArrayList<>();
    private final List<ConfigEntry> entries = new ArrayList<>();
    private String comment;
    private String translation;
    private BooleanSupplier loaded = () -> false;
    private Runnable save = () -> {};
    private Runnable beforeChange = () -> {};
    private final ConfigEntry.Backing backing = new ConfigEntry.Backing() {
        @Override
        public boolean loaded() {
            return loaded.getAsBoolean();
        }

        @Override
        public void beforeChange() {
            beforeChange.run();
        }

        @Override
        public void save() {
            save.run();
        }
    };

    public ConfigRecorder(String modId, String file) {
        this.modId = Objects.requireNonNull(modId, "modId");
        this.file = Objects.requireNonNull(file, "file");
    }

    public void comment(String text) {
        comment = Objects.requireNonNull(text, "comment");
    }

    public void translation(String key) {
        translation = Objects.requireNonNull(key, "key");
    }

    public void push(String section) {
        path.add(Objects.requireNonNull(section, "section"));
        comment = null;
        translation = null;
    }

    public void pop() {
        path.remove(path.size() - 1);
    }

    private void add(String name, ConfigEntry.Kind kind, Object fallback, Number min, Number max, List<String> options,
            Supplier<?> get, Consumer<Object> set, Predicate<Object> accepts) {
        entries.add(new ConfigEntry(modId, file, path, name, comment, translation, kind, fallback, min, max, options, get,
                set, accepts, backing));
        comment = null;
        translation = null;
    }

    public void define(String name, boolean fallback, Supplier<Boolean> get, Consumer<Boolean> set) {
        add(name, ConfigEntry.Kind.BOOLEAN, fallback, null, null, List.of(), get, value -> set.accept((Boolean) value),
                value -> value instanceof Boolean);
    }

    public void define(String name, int fallback, int min, int max, Supplier<Integer> get, Consumer<Integer> set) {
        add(name, ConfigEntry.Kind.INT, fallback, min, max, List.of(), get,
                value -> set.accept(((Number) value).intValue()),
                value -> value instanceof Integer number && number >= min && number <= max);
    }

    public void define(String name, double fallback, double min, double max, Supplier<Double> get,
            Consumer<Double> set) {
        add(name, ConfigEntry.Kind.DOUBLE, fallback, min, max, List.of(), get,
                value -> set.accept(((Number) value).doubleValue()),
                value -> value instanceof Number number && number.doubleValue() >= min && number.doubleValue() <= max);
    }

    public void define(String name, String fallback, Predicate<String> valid, Supplier<String> get,
            Consumer<String> set) {
        add(name, ConfigEntry.Kind.STRING, fallback, null, null, List.of(), get, value -> set.accept((String) value),
                value -> value instanceof String text && valid.test(text));
    }

    public void define(String name, List<String> fallback, Supplier<List<String>> get, Consumer<List<String>> set) {
        add(name, ConfigEntry.Kind.LIST, List.copyOf(fallback), null, null, List.of(), get,
                value -> set.accept(((List<?>) value).stream().map(String.class::cast).toList()),
                value -> value instanceof List<?> list && list.stream().allMatch(String.class::isInstance));
    }

    public <E extends Enum<E>> void define(String name, E fallback, Supplier<E> get, Consumer<E> set) {
        Class<E> type = fallback.getDeclaringClass();
        List<String> names = Arrays.stream(type.getEnumConstants()).map(Enum::name).toList();
        add(name, ConfigEntry.Kind.ENUM, fallback, null, null, names, get,
                value -> set.accept(value instanceof Enum<?> constant ? type.cast(constant)
                        : Enum.valueOf(type, (String) value)),
                value -> type.isInstance(value) || value instanceof String text && names.contains(text));
    }

    /**
     * Marks the file as a synced one. {@code sharedFile} is true where worlds without a file of their own read the
     * file in the config folder; {@code beforeChange} runs before a value is set, so the world can get its own file.
     */
    public void synced(boolean sharedFile, Runnable beforeChange) {
        this.beforeChange = Objects.requireNonNull(beforeChange, "beforeChange");
        ConfigRegistry.markSynced(modId, file, sharedFile);
    }

    /** Called when the mod registers the file: {@code loaded} says whether values can be changed, {@code save} writes. */
    public void finish(BooleanSupplier loaded, Runnable save) {
        this.loaded = Objects.requireNonNull(loaded, "loaded");
        this.save = Objects.requireNonNull(save, "save");
        ConfigRegistry.add(modId, entries);
    }
}
