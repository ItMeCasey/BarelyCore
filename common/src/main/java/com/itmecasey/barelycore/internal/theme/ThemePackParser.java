package com.itmecasey.barelycore.internal.theme;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.itmecasey.barelycore.api.theme.Theme;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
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
    public record ParsedTheme(Theme theme, String displayName, Map<String, String> sprites, ThemeLook look) {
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
        Map<String, ThemePart> parts = new LinkedHashMap<>();
        if (root.has("sprites") && root.get("sprites").isJsonObject()) {
            JsonObject spriteObj = root.getAsJsonObject("sprites");
            for (var entry : spriteObj.entrySet()) {
                ThemePart part = part(entry.getValue());
                if (part != null) {
                    String key = entry.getKey().trim();
                    sprites.put(key, part.texture());
                    parts.put(key, part);
                }
            }
        }

        List<ThemeEffect> effects = new ArrayList<>();
        if (root.has("effects") && root.get("effects").isJsonArray()) {
            for (JsonElement element : root.getAsJsonArray("effects")) {
                if (element.isJsonObject()) {
                    ThemeEffect effect = effect(element.getAsJsonObject());
                    if (effect != null) {
                        effects.add(effect);
                    }
                }
            }
        }
        JsonObject title = root.has("title") && root.get("title").isJsonObject() ? root.getAsJsonObject("title")
                : new JsonObject();
        ThemeLook look = new ThemeLook(Collections.unmodifiableMap(parts), List.copyOf(effects),
                pick(ThemeLook.Intro.class, stringOr(root, "intro", null), ThemeLook.Intro.NONE),
                flag(title, "typed"), flag(title, "cursor"));

        return new ParsedTheme(base.with(id, changes), displayName, Collections.unmodifiableMap(sprites), look);
    }

    /** A texture id, or an object with {@code texture}, {@code border} and {@code fill}. */
    private static ThemePart part(JsonElement value) {
        if (value == null) {
            return null;
        }
        if (value.isJsonPrimitive() && value.getAsJsonPrimitive().isString()) {
            String texture = value.getAsString().trim();
            return texture.isEmpty() ? null : ThemePart.plain(texture);
        }
        if (!value.isJsonObject()) {
            return null;
        }
        JsonObject object = value.getAsJsonObject();
        String texture = stringOr(object, "texture", null);
        if (texture == null) {
            return null;
        }
        int[] border = new int[4];
        JsonElement sides = object.get("border");
        if (sides != null && sides.isJsonArray() && sides.getAsJsonArray().size() == 4) {
            for (int i = 0; i < 4; i++) {
                border[i] = Math.max(0, sides.getAsJsonArray().get(i).getAsInt());
            }
        } else if (sides != null && sides.isJsonPrimitive()) {
            Arrays.fill(border, Math.max(0, sides.getAsInt()));
        }
        return new ThemePart(texture, border[0], border[1], border[2], border[3],
                "stretch".equals(stringOr(object, "fill", "tile")));
    }

    private static ThemeEffect effect(JsonObject object) {
        ThemeEffect.Type type = pick(ThemeEffect.Type.class, stringOr(object, "type", null), null);
        if (type == null) {
            return null;
        }
        ThemePart part = part(object);
        boolean drawn = type == ThemeEffect.Type.FALL || type == ThemeEffect.Type.SPARKS || type == ThemeEffect.Type.RINGS;
        List<Integer> colors = new ArrayList<>();
        if (object.has("colors") && object.get("colors").isJsonArray()) {
            for (JsonElement element : object.getAsJsonArray("colors")) {
                Integer color = Theme.parseColor(element.getAsString());
                if (color != null) {
                    colors.add(color);
                }
            }
        }
        if (drawn ? colors.isEmpty() : part == null) {
            return null;
        }
        return new ThemeEffect(type, part, pick(ThemeEffect.Anchor.class, stringOr(object, "anchor", null), null),
                (int) number(object, "x", 0), (int) number(object, "y", 0), (int) number(object, "min_width", 0),
                (int) number(object, "min_height", 0),
                pick(ThemeEffect.Source.class, stringOr(object, "source", null), ThemeEffect.Source.TIME),
                Math.max(50, (int) number(object, "period", 3000)), number(object, "min", 0), number(object, "max", 1),
                number(object, "speed_x", 0), number(object, "speed_y", 0), number(object, "parallax", 0),
                Math.max(1, (int) number(object, "frames", 1)), Math.max(0, Math.min(200, (int) number(object, "count", 12))),
                Math.max(1, Math.min(4, (int) number(object, "size", 1))), List.copyOf(colors));
    }

    private static float number(JsonObject object, String key, float fallback) {
        JsonElement value = object.get(key);
        return value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber() ? value.getAsFloat()
                : fallback;
    }

    private static boolean flag(JsonObject object, String key) {
        JsonElement value = object.get(key);
        return value != null && value.isJsonPrimitive() && value.getAsBoolean();
    }

    private static <T extends Enum<T>> T pick(Class<T> type, String name, T fallback) {
        if (name != null) {
            for (T value : type.getEnumConstants()) {
                if (value.name().equalsIgnoreCase(name)) {
                    return value;
                }
            }
        }
        return fallback;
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
