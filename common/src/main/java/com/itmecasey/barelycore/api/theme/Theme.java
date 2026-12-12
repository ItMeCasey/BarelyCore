package com.itmecasey.barelycore.api.theme;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

/**
 * A named set of GUI colors (ARGB). A class rather than a record, so colors can be added later without breaking the
 * mods built against an older version.
 */
public final class Theme {
    public enum Color {
        PANEL, PANEL_LIGHT, PANEL_SHADOW, EDGE, SLOT, SLOT_LIGHT, SLOT_SHADOW, TEXT, TEXT_MUTED, HOVER, SLOT_HOVER,
        TRACK, TRACK_EDGE, GAUGE_FRAME, GAUGE_GLASS, GAUGE_TICK, ACCENT;

        /** The name in theme files, such as {@code panel_light}. */
        public String key() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    private final String id;
    private final Map<Color, Integer> colors;

    private Theme(String id, Map<Color, Integer> colors) {
        this.id = id;
        this.colors = colors;
    }

    public String id() {
        return id;
    }

    public int color(Color color) {
        return colors.get(color);
    }

    /** A copy with the given colors replaced. */
    public Theme with(String newId, Map<Color, Integer> changes) {
        EnumMap<Color, Integer> map = new EnumMap<>(colors);
        map.putAll(changes);
        return new Theme(newId, Collections.unmodifiableMap(map));
    }

    public static final Theme LIGHT = of("light",
            0xFFC6C6C6, 0xFFFFFFFF, 0xFF555555, 0xFF000000, 0xFF8B8B8B, 0xFFFFFFFF, 0xFF373737, 0xFF404040, 0xFF6B6B6B,
            0x40FFFFFF, 0x80FFFFFF, 0xFF5A5A5A, 0xFF3A3A3A, 0xFF1B1B1B, 0xFF30303A, 0x80FFFFFF, 0xFFF2C94C);
    public static final Theme MEDIUM = of("medium",
            0xFF76767C, 0xFF9C9CA2, 0xFF404046, 0xFF000000, 0xFF55555B, 0xFF9C9CA2, 0xFF26262A, 0xFFFFFFFF, 0xFFD8D8DC,
            0x40FFFFFF, 0x60FFFFFF, 0xFF3E3E44, 0xFF28282C, 0xFF151515, 0xFF2A2A34, 0x80FFFFFF, 0xFFF2C94C);
    public static final Theme DARK = of("dark",
            0xFF2B2B30, 0xFF4A4A52, 0xFF141417, 0xFF000000, 0xFF1C1C20, 0xFF4A4A52, 0xFF0B0B0D, 0xFFE4E4E8, 0xFFA0A0A8,
            0x30FFFFFF, 0x40FFFFFF, 0xFF45454C, 0xFF2A2A30, 0xFF000000, 0xFF18181E, 0x60FFFFFF, 0xFFF2C94C);

    private static Theme of(String id, int... argb) {
        EnumMap<Color, Integer> map = new EnumMap<>(Color.class);
        for (Color color : Color.values()) {
            map.put(color, argb[color.ordinal()]);
        }
        return new Theme(id, Collections.unmodifiableMap(map));
    }

    /** Reads {@code #RRGGBB} or {@code #AARRGGBB}; {@code null} if the text is neither. */
    public static Integer parseColor(String text) {
        if (text == null || !text.matches("#([0-9a-fA-F]{6}|[0-9a-fA-F]{8})")) {
            return null;
        }
        int value = Integer.parseUnsignedInt(text.substring(1), 16);
        return text.length() == 7 ? 0xFF000000 | value : value;
    }
}
