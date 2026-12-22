package com.itmecasey.barelycore.internal.theme;

import java.util.List;
import java.util.Map;

/** Everything about a theme besides its colors. */
public record ThemeLook(Map<String, ThemePart> parts, List<ThemeEffect> effects, Intro intro, boolean typedTitle,
                        boolean titleCursor) {
    public static final ThemeLook NONE = new ThemeLook(Map.of(), List.of(), Intro.NONE, false, false);

    /** How a panel appears when its screen opens. */
    public enum Intro { NONE, DRAW, WARM, FLICKER }

    /** The first of these parts the theme has, or null. */
    public ThemePart part(String... names) {
        for (String name : names) {
            ThemePart part = parts.get(name);
            if (part != null) {
                return part;
            }
        }
        return null;
    }
}
