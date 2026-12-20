package com.itmecasey.barelycore.internal;

import com.itmecasey.barelycore.api.client.Themes;
import com.itmecasey.barelycore.api.theme.Theme;
import com.itmecasey.barelycore.internal.theme.ThemePackParser;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Remembers the chosen theme in {@code config/barelycore-gui.txt}, applies resource pack color overrides from
 * {@code assets/barelycore/themes/<id>.json}, and supports custom themes parsed by {@link ThemePackParser}.
 */
public final class ThemeStore {
    private static final Logger LOGGER = LoggerFactory.getLogger("barelycore");
    private static final List<Theme> BUILT_IN = List.of(Theme.LIGHT, Theme.MEDIUM, Theme.DARK);
    private static final Map<String, Theme> LOADED = new HashMap<>();
    private static final Map<String, ThemePackParser.ParsedTheme> CUSTOM = new LinkedHashMap<>();
    private static String selected;

    private ThemeStore() {
    }

    public static Theme current() {
        if (selected == null) {
            selected = read();
        }
        return AppearanceStore.apply(LOADED.computeIfAbsent(selected, ThemeStore::load));
    }

    public static List<Theme> all() {
        List<Theme> result = new ArrayList<>(BUILT_IN.size() + CUSTOM.size());
        result.addAll(BUILT_IN);
        for (var parsed : CUSTOM.values()) {
            if (!isBuiltIn(parsed.theme().id())) {
                result.add(parsed.theme());
            }
        }
        return Collections.unmodifiableList(result);
    }

    public static String displayName(String id) {
        var custom = CUSTOM.get(id);
        return custom != null ? custom.displayName() : null;
    }

    public static Map<String, String> sprites(String id) {
        var custom = CUSTOM.get(id);
        return custom != null ? custom.sprites() : Map.of();
    }

    public static void registerCustom(ThemePackParser.ParsedTheme parsed) {
        if (parsed == null) return;
        String id = parsed.theme().id();
        CUSTOM.put(id, parsed);
        LOADED.remove(id);
    }

    public static void clearCustom() {
        CUSTOM.clear();
        LOADED.clear();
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

    private static boolean isBuiltIn(String id) {
        return "light".equals(id) || "medium".equals(id) || "dark".equals(id);
    }

    private static Theme base(String id) {
        for (Theme theme : BUILT_IN) {
            if (theme.id().equals(id)) return theme;
        }
        var custom = CUSTOM.get(id);
        if (custom != null) return custom.theme();
        return Theme.LIGHT;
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
        var custom = CUSTOM.get(id);
        if (custom != null) {
            return custom.theme();
        }
        Theme theme = base(id);
        var resource = Canvases.themeResource(theme.id());
        if (resource.isEmpty()) {
            return theme;
        }
        try (Reader reader = resource.get().openAsReader()) {
            StringBuilder sb = new StringBuilder();
            char[] buf = new char[1024];
            int n;
            while ((n = reader.read(buf)) >= 0) {
                sb.append(buf, 0, n);
            }
            return ThemePackParser.parse(theme.id(), sb.toString()).theme();
        } catch (IOException | RuntimeException e) {
            LOGGER.warn("Bad theme file for {}", theme.id(), e);
            return theme;
        }
    }
}
