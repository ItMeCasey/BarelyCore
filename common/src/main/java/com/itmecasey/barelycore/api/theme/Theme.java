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
        PANEL, BORDER, BUTTON, SLOT, SLOT_BORDER, TEXT, TEXT_MUTED, HOVER, ACCENT, TRACK;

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
            0xFFE6E6EF, 0xFF8C8CA6, 0xFFCBCBDA, 0xFFC6C6D6, 0xFF9A9AB2, 0xFF1A1830, 0xFF5A5A76, 0x30FFFFFF,
            0xFFC07F12, 0xFFB4B4C6);
    public static final Theme MEDIUM = of("medium",
            0xFF55546E, 0xFF8583A4, 0xFF67668A, 0xFF3C3B52, 0xFF76749A, 0xFFF4F2FF, 0xFFC9C5E4, 0x28FFFFFF,
            0xFFF2B33D, 0xFF33324A);
    public static final Theme DARK = of("dark",
            0xFF1A1830, 0xFF625C8E, 0xFF322E50, 0xFF0B0A14, 0xFF34304F, 0xFFF4F2FF, 0xFFA9A4C8, 0x22FFFFFF,
            0xFFF2B33D, 0xFF3B3758);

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
