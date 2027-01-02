package com.itmecasey.barelycore.internal;

import com.itmecasey.barelycore.api.client.Themes;
import com.itmecasey.barelycore.api.theme.Theme;
import com.itmecasey.barelycore.internal.theme.ThemeLook;
import com.itmecasey.barelycore.internal.theme.ThemePackParser;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Remembers the chosen theme in {@code config/barelycore-gui.txt} and finds the themes: the three color modes, then
 * every {@code assets/barelycore/themes/<id>.json} in Core, other mods and resource packs.
 */
public final class ThemeStore {
    private static final Logger LOGGER = LoggerFactory.getLogger("barelycore");
    private static final List<Theme> BUILT_IN = List.of(Theme.LIGHT, Theme.MEDIUM, Theme.DARK);
    private static final Map<String, Theme> LOADED = new HashMap<>();
    private static final Map<String, ThemePackParser.ParsedTheme> CUSTOM = new LinkedHashMap<>();
    private static final long FULL_AGE = 14;
    private static boolean scanned;
    private static String selected;
    private static String agedFor;
    private static long started;

    private ThemeStore() {
    }

    public static Theme current() {
        scan();
        if (selected == null) {
            selected = read();
        }
        return AppearanceStore.apply(LOADED.computeIfAbsent(selected, ThemeStore::load));
    }

    public static List<Theme> all() {
        scan();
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

    /** Reads the theme files again the next time a theme is needed; called after every resource reload. */
    public static void invalidate() {
        scanned = false;
        selected = null;
        ThemeArt.clear();
        GlyphStore.clear();
        VanillaRestyle.changed();
    }

    private static void scan() {
        if (scanned) {
            return;
        }
        scanned = true;
        CUSTOM.clear();
        LOADED.clear();
        Canvases.themeFiles().forEach((name, resource) -> {
            try (var reader = resource.openAsReader()) {
                var parsed = ThemePackParser.parse(name, reader.lines().collect(Collectors.joining("\n")));
                CUSTOM.put(parsed.theme().id(), parsed);
            } catch (IOException | RuntimeException e) {
                LOGGER.warn("Bad theme file {}", name, e);
            }
        });
    }

    static ThemeLook look() {
        current();
        var custom = CUSTOM.get(selected);
        return custom != null ? custom.look() : ThemeLook.NONE;
    }

    /** How long the chosen theme has been in use, 0 when new to 1 after two weeks. */
    static double age() {
        current();
        if (!selected.equals(agedFor)) {
            agedFor = selected;
            started = firstDay(selected);
        }
        return Math.max(0, Math.min(1, (LocalDate.now().toEpochDay() - started) / (double) FULL_AGE));
    }

    /** The day a theme was first used, kept in {@code config/barelycore-theme-days.properties}. */
    private static long firstDay(String id) {
        Path file = file().resolveSibling("barelycore-theme-days.properties");
        Properties days = new Properties();
        try {
            if (Files.exists(file)) {
                try (Reader in = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                    days.load(in);
                }
            }
            String day = days.getProperty(id);
            if (day != null) {
                return Long.parseLong(day);
            }
            days.setProperty(id, Long.toString(LocalDate.now().toEpochDay()));
            Files.createDirectories(file.getParent());
            try (Writer out = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                days.store(out, null);
            }
        } catch (IOException | IllegalArgumentException e) {
            LOGGER.warn("Could not keep the first day of a GUI theme", e);
        }
        return LocalDate.now().toEpochDay();
    }

    public static void select(String id) {
        selected = base(id).id();
        ThemeArt.clear();
        VanillaRestyle.changed();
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

    /** A screen has opened. */
    public static void opened() {
        ThemeMotion.open();
    }

    private static boolean isBuiltIn(String id) {
        return "light".equals(id) || "medium".equals(id) || "dark".equals(id);
    }

    private static Theme base(String id) {
        scan();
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
        return custom != null ? custom.theme() : base(id);
    }
}
