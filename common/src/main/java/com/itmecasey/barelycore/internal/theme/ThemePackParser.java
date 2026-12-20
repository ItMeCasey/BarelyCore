package com.itmecasey.barelycore.internal.theme;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.itmecasey.barelycore.api.theme.Theme;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Pure Java parser for custom Barely Core theme JSON files.
 *
 * <p>Supports both the full schema ({@code id}, {@code name}, {@code base}, {@code colors}, {@code sprites})
 * and the legacy flat override schema ({@code {"panel": "#1A1830", ...}}).</p>
 */
public final class ThemePackParser {
    private ThemePackParser() {
    }

    /** Parsed theme definition loaded from a resource/data pack JSON file. */
    public record ParsedTheme(Theme theme, String displayName, Map<String, String> sprites) {
    }

    public static ParsedTheme parse(String fallbackId, String jsonText) {
        JsonObject root = JsonParser.parseString(jsonText).getAsJsonObject();

        String id = stringOr(root, "id", fallbackId);
        if (id == null || id.isBlank()) {
            id = "custom";
        }
        id = id.toLowerCase(Locale.ROOT).trim();

        String baseId = stringOr(root, "base", isBuiltIn(id) ? id : "dark");
        Theme base = baseTheme(baseId);

        String displayName = stringOr(root, "name", null);

        JsonObject colorObj = root.has("colors") && root.get("colors").isJsonObject()
                ? root.getAsJsonObject("colors")
                : root;

        Map<Theme.Color, Integer> changes = new EnumMap<>(Theme.Color.class);
        for (Theme.Color color : Theme.Color.values()) {
            JsonElement value = colorObj.get(color.key());
            if (value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isString()) {
                Integer parsed = Theme.parseColor(value.getAsString());
                if (parsed != null) {
                    changes.put(color, parsed);
                }
            }
        }

        Map<String, String> sprites = new LinkedHashMap<>();
        if (root.has("sprites") && root.get("sprites").isJsonObject()) {
            JsonObject spriteObj = root.getAsJsonObject("sprites");
            for (var entry : spriteObj.entrySet()) {
                JsonElement val = entry.getValue();
                if (val != null && val.isJsonPrimitive() && val.getAsJsonPrimitive().isString()) {
                    String s = val.getAsString().trim();
                    if (!s.isEmpty()) {
                        sprites.put(entry.getKey().trim(), s);
                    }
                }
            }
        }

        return new ParsedTheme(base.with(id, changes), displayName, Collections.unmodifiableMap(sprites));
    }

    private static boolean isBuiltIn(String id) {
        return "light".equals(id) || "medium".equals(id) || "dark".equals(id);
    }

    private static Theme baseTheme(String id) {
        if ("light".equalsIgnoreCase(id)) return Theme.LIGHT;
        if ("medium".equalsIgnoreCase(id)) return Theme.MEDIUM;
        return Theme.DARK;
    }

    private static String stringOr(JsonObject obj, String key, String fallback) {
        JsonElement el = obj.get(key);
        if (el != null && el.isJsonPrimitive() && el.getAsJsonPrimitive().isString()) {
            String s = el.getAsString().trim();
            return s.isEmpty() ? fallback : s;
        }
        return fallback;
    }
}
