package com.itmecasey.barelycore.internal;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.itmecasey.barelycore.api.client.Themes;
import com.itmecasey.barelycore.api.theme.Theme;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Remembers the chosen theme in {@code config/barelycore-gui.txt} and applies resource pack color overrides from
 * {@code assets/barelycore/themes/<id>.json}, an object of color names to {@code #RRGGBB} or {@code #AARRGGBB}.
 */
public final class ThemeStore {
    private static final Logger LOGGER = LoggerFactory.getLogger("barelycore");
    private static final Map<String, Theme> LOADED = new HashMap<>();
    private static String selected;

    private ThemeStore() {
    }

    public static Theme current() {
        if (selected == null) {
            selected = read();
        }
        return AppearanceStore.apply(LOADED.computeIfAbsent(selected, ThemeStore::load));
    }

    public static void select(String id) {
        selected = base(id).id();
        try {
            Path file = file();
            Files.createDirectories(file.getParent());
            Files.writeString(file, selected, StandardCharsets.UTF_8);
        } catch (IOException e) {
            LOGGER.warn("Could not save the GUI theme", e);
        }
    }

    public static void cycle() {
        current();
        String now = selected;
        var themes = Themes.all();
        for (int i = 0; i < themes.size(); i++) {
            if (themes.get(i).id().equals(now)) {
                select(themes.get((i + 1) % themes.size()).id());
                return;
            }
        }
    }

    /** Forgets loaded colors, so changed resource packs show on the next screen. */
    public static void reload() {
        LOADED.clear();
    }

    private static Theme base(String id) {
        return Themes.all().stream().filter(theme -> theme.id().equals(id)).findFirst().orElse(Theme.LIGHT);
    }

    private static Path file() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("config").resolve("barelycore-gui.txt");
    }

    private static String read() {
        try {
            return Files.exists(file()) ? base(Files.readString(file(), StandardCharsets.UTF_8).trim()).id() : "light";
        } catch (IOException e) {
            LOGGER.warn("Could not read the GUI theme", e);
            return "light";
        }
    }

    private static Theme load(String id) {
        Theme theme = base(id);
        var resource = Canvases.themeResource(theme.id());
        if (resource.isEmpty()) {
            return theme;
        }
        try (Reader reader = resource.get().openAsReader()) {
            JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
            Map<Theme.Color, Integer> changes = new EnumMap<>(Theme.Color.class);
            for (Theme.Color color : Theme.Color.values()) {
                JsonElement value = json.get(color.key());
                Integer parsed = value == null ? null : Theme.parseColor(value.getAsString());
                if (parsed != null) {
                    changes.put(color, parsed);
                }
            }
            return theme.with(theme.id(), changes);
        } catch (IOException | RuntimeException e) {
            LOGGER.warn("Bad theme file for {}", theme.id(), e);
            return theme;
        }
    }
}
