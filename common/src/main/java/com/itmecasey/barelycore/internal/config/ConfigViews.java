package com.itmecasey.barelycore.internal.config;

import com.itmecasey.barelycore.api.config.ConfigEntry;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * The values a config screen works on, for where the player is. A synced value is this world's own in a single player
 * world, the server's and read only on someone else's server, and the default for worlds made later on the title
 * screen. Every other value is itself everywhere.
 */
public final class ConfigViews {
    /** Where the player is when the screen opens. */
    public enum Place { MENU, WORLD, SERVER }

    /** Which values a view shows. */
    public enum Scope { OWN, NEW_WORLDS, SERVER }

    public record View(ConfigEntry entry, Scope scope) {}

    private ConfigViews() {}

    /** The folder, inside the game folder, whose files new worlds start from. Forge and NeoForge use the same one. */
    public static Path defaultsFolder(Path gameDir) {
        return gameDir.resolve("defaultconfigs");
    }

    public static List<View> of(String modId, Place place, Path gameDir, Path configDir) {
        List<View> views = new ArrayList<>();
        Map<String, DefaultsFile> files = new HashMap<>();
        List<ConfigEntry> entries = ConfigRegistry.entries(modId);
        for (ConfigEntry entry : entries) {
            if (!ConfigRegistry.synced(modId, entry.file()) || place == Place.WORLD) {
                views.add(new View(entry, Scope.OWN));
            } else if (place == Place.SERVER) {
                views.add(new View(copy(entry, entry::value, value -> {}, backing(() -> false, () -> {})), Scope.SERVER));
            } else {
                DefaultsFile file = files.computeIfAbsent(entry.file(), name -> new DefaultsFile(
                        defaultsFolder(gameDir).resolve(name), configDir.resolve(name),
                        ConfigRegistry.sharedFile(modId, name),
                        entries.stream().filter(other -> other.file().equals(name)).toList()));
                views.add(new View(copy(entry, () -> file.get(entry), value -> file.put(entry, value),
                        backing(() -> true, file::save)), Scope.NEW_WORLDS));
            }
        }
        return views;
    }

    private static ConfigEntry copy(ConfigEntry entry, java.util.function.Supplier<?> get,
            java.util.function.Consumer<Object> set, ConfigEntry.Backing backing) {
        return new ConfigEntry(entry.modId(), entry.file(), entry.path(), entry.name(), entry.comment(),
                entry.translationKey(), entry.kind(), entry.defaultValue(), entry.min(), entry.max(), entry.options(),
                get, set, entry::accepts, backing);
    }

    private static ConfigEntry.Backing backing(java.util.function.BooleanSupplier loaded, Runnable save) {
        return new ConfigEntry.Backing() {
            @Override
            public boolean loaded() {
                return loaded.getAsBoolean();
            }

            @Override
            public void save() {
                save.run();
            }
        };
    }

    static String key(ConfigEntry entry) {
        return entry.path().isEmpty() ? entry.name() : String.join(".", entry.path()) + "." + entry.name();
    }

    /** One file of defaults for new worlds, read once and written whole on every change. */
    static final class DefaultsFile {
        private final Path file;
        private final Path shared;
        private final boolean sharedFile;
        private final List<ConfigEntry> entries;
        private final Map<String, Object> values = new LinkedHashMap<>();

        DefaultsFile(Path file, Path shared, boolean sharedFile, List<ConfigEntry> entries) {
            this.file = file;
            this.shared = shared;
            this.sharedFile = sharedFile;
            this.entries = entries;
            Path source = Files.isRegularFile(file) ? file : shared;
            Map<String, String> raw = Map.of();
            if (Files.isRegularFile(source)) {
                try {
                    raw = DefaultsToml.read(Files.readString(source));
                } catch (IOException exception) {
                    Logger.getLogger("barelycore").log(Level.WARNING, "Could not read " + source, exception);
                }
            }
            for (ConfigEntry entry : entries) {
                Object parsed = parse(entry, raw.get(key(entry)));
                values.put(key(entry), parsed != null && entry.accepts(parsed) ? parsed : entry.defaultValue());
            }
        }

        private static Object parse(ConfigEntry entry, String raw) {
            if (raw == null) {
                return null;
            }
            try {
                return switch (entry.kind()) {
                    case BOOLEAN -> raw.equals("true") ? Boolean.TRUE : raw.equals("false") ? Boolean.FALSE : null;
                    case INT -> (Object) Integer.valueOf(raw.replace("_", ""));
                    case DOUBLE -> (Object) Double.valueOf(raw.replace("_", ""));
                    case STRING -> raw;
                    case LIST -> TomlLists.read(raw);
                    case ENUM -> constant(entry, raw);
                };
            } catch (IllegalArgumentException invalid) {
                return null;
            }
        }

        @SuppressWarnings({"unchecked", "rawtypes"})
        private static Object constant(ConfigEntry entry, String name) {
            return Enum.valueOf(((Enum) entry.defaultValue()).getDeclaringClass(), name);
        }

        Object get(ConfigEntry entry) {
            return values.get(key(entry));
        }

        void put(ConfigEntry entry, Object value) {
            Object stored = value;
            if (entry.kind() == ConfigEntry.Kind.ENUM && value instanceof String name) {
                stored = constant(entry, name);
            } else if (entry.kind() == ConfigEntry.Kind.DOUBLE) {
                stored = ((Number) value).doubleValue();
            }
            values.put(key(entry), stored);
        }

        void save() {
            try {
                // NeoForge starts a missing shared file from defaultconfigs. Worlds that already exist read the
                // shared file, so it has to exist, with the mod's own defaults, before a new default is written.
                if (sharedFile && !Files.exists(shared)) {
                    write(shared, false);
                }
                write(file, true);
            } catch (IOException exception) {
                Logger.getLogger("barelycore").log(Level.WARNING, "Could not save " + file, exception);
            }
        }

        private void write(Path target, boolean current) throws IOException {
            Map<String, StringBuilder> sections = new LinkedHashMap<>();
            sections.put("", new StringBuilder());
            for (ConfigEntry entry : entries) {
                StringBuilder text = sections.computeIfAbsent(String.join(".", entry.path()), key -> new StringBuilder());
                if (entry.comment() != null) {
                    entry.comment().lines().forEach(line -> text.append("# ").append(line).append('\n'));
                }
                text.append(entry.name()).append(" = ")
                        .append(DefaultsToml.value(current ? values.get(key(entry)) : entry.defaultValue())).append('\n');
            }
            StringBuilder out = new StringBuilder();
            sections.forEach((section, text) -> {
                if (!section.isEmpty()) {
                    out.append('[').append(section).append("]\n");
                }
                out.append(text);
            });
            Files.createDirectories(target.toAbsolutePath().getParent());
            Path temporary = target.resolveSibling(target.getFileName() + ".tmp");
            Files.writeString(temporary, out);
            Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
