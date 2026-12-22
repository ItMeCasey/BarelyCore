package com.itmecasey.barelycore.internal;

import com.itmecasey.barelycore.api.theme.Theme;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import com.itmecasey.barelycore.internal.appearance.Appearance;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.Map;
import java.util.Properties;
import net.minecraft.client.Minecraft;
import org.slf4j.LoggerFactory;

/** Remembers the player's GUI appearance in {@code config/barelycore-appearance.properties}. */
public final class AppearanceStore {
    private static Appearance current;
    private static Theme themedFrom;
    private static Theme themed;
    private static Theme vanillaTheme;

    private AppearanceStore() {
    }

    public static Appearance get() {
        if (current == null) {
            current = load();
        }
        return current;
    }

    /** Uses new settings from the next frame; {@link #save} keeps them. */
    public static void set(Appearance appearance) {
        if (appearance.equals(current)) {
            return;
        }
        current = appearance;
        themedFrom = null;
        PanelTextures.clear();
        VanillaRestyle.changed();
    }

    public static void save() {
        Path file = file();
        try {
            Files.createDirectories(file.getParent());
            try (Writer out = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                get().write().store(out, null);
            }
        } catch (IOException e) {
            LoggerFactory.getLogger("barelycore").warn("Could not save the GUI appearance", e);
        }
    }

    private static Path file() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("config")
                .resolve("barelycore-appearance.properties");
    }

    private static Appearance load() {
        Path file = file();
        if (!Files.exists(file)) {
            return Appearance.DEFAULT;
        }
        Properties properties = new Properties();
        try (Reader in = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            properties.load(in);
        } catch (IOException | IllegalArgumentException e) {
            LoggerFactory.getLogger("barelycore").warn("Could not read the GUI appearance", e);
        }
        return Appearance.read(properties);
    }

    /** The colors to draw with: the color mode's, with the player's accent, or the vanilla ones. */
    static Theme apply(Theme mode) {
        Appearance now = get();
        if (now.vanilla()) {
            if (vanillaTheme == null) {
                Map<Color, Integer> colors = new EnumMap<>(Color.class);
                colors.put(Color.PANEL, 0xFFC6C6C6);
                colors.put(Color.BORDER, 0xFF373737);
                colors.put(Color.BUTTON, 0xFFC6C6C6);
                colors.put(Color.SLOT, 0xFF8B8B8B);
                colors.put(Color.SLOT_BORDER, 0xFF373737);
                colors.put(Color.TEXT, 0xFF404040);
                colors.put(Color.TEXT_MUTED, 0xFF5E5E5E);
                colors.put(Color.HOVER, 0x30FFFFFF);
                colors.put(Color.ACCENT, 0xFF3C8527);
                colors.put(Color.TRACK, 0xFF8B8B8B);
                vanillaTheme = Theme.LIGHT.with("vanilla", colors);
            }
            return vanillaTheme;
        }
        if (now.accent() == Appearance.THEME_ACCENT) {
            return mode;
        }
        if (themedFrom != mode) {
            themedFrom = mode;
            themed = mode.with(mode.id(), Map.of(Color.ACCENT, 0xFF000000 | now.accent()));
        }
        return themed;
    }
}
