package com.itmecasey.barelycore.api.model;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Lightweight parser and lookup table for Wavefront {@code .mtl} material libraries.
 * Handles {@code newmtl}, {@code map_Kd}, {@code Kd}, {@code d}, {@code Tr}, and {@code Ke}.
 */
public final class ObjMaterialLibrary {
    public static final ObjMaterialLibrary EMPTY = new ObjMaterialLibrary(Collections.emptyMap());

    private final Map<String, ObjMaterial> materials;

    private ObjMaterialLibrary(Map<String, ObjMaterial> materials) {
        this.materials = materials;
    }

    /** Parses an {@code .mtl} document string into an immutable library. */
    public static ObjMaterialLibrary parse(String source, Consumer<String> warnings) {
        if (source == null || source.isBlank()) {
            return EMPTY;
        }
        Map<String, ObjMaterial> map = new LinkedHashMap<>();
        String currentName = null;
        String currentMap = null;
        float r = 1.0f, g = 1.0f, b = 1.0f, a = 1.0f;
        boolean emissive = false;

        String[] lines = source.split("\\r?\\n");
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            int space = line.indexOf(' ');
            if (space < 0) {
                continue;
            }
            String key = line.substring(0, space);
            String value = line.substring(space + 1).trim();
            switch (key) {
                case "newmtl" -> {
                    if (currentName != null) {
                        map.put(currentName, new ObjMaterial(currentName, currentMap, packArgb(a, r, g, b), emissive));
                    }
                    currentName = value;
                    currentMap = null;
                    r = g = b = a = 1.0f;
                    emissive = false;
                }
                case "map_Kd" -> currentMap = extractTextureToken(value);
                case "Kd" -> {
                    float[] rgb = parseFloats(value, 3);
                    if (rgb != null) {
                        r = clamp01(rgb[0]);
                        g = clamp01(rgb[1]);
                        b = clamp01(rgb[2]);
                    } else if (warnings != null) {
                        warnings.accept("Invalid Kd value on MTL line " + (i + 1) + ": " + value);
                    }
                }
                case "d" -> {
                    Float alpha = parseSingleFloat(value);
                    if (alpha != null) {
                        a = clamp01(alpha);
                    }
                }
                case "Tr" -> {
                    Float transparency = parseSingleFloat(value);
                    if (transparency != null) {
                        a = clamp01(1.0f - transparency);
                    }
                }
                case "Ke" -> {
                    float[] ke = parseFloats(value, 3);
                    if (ke != null && (ke[0] > 0.001f || ke[1] > 0.001f || ke[2] > 0.001f)) {
                        emissive = true;
                    }
                }
                default -> {
                    // Ignore unsupported MTL directives cleanly.
                }
            }
        }
        if (currentName != null) {
            map.put(currentName, new ObjMaterial(currentName, currentMap, packArgb(a, r, g, b), emissive));
        }
        return map.isEmpty() ? EMPTY : new ObjMaterialLibrary(Collections.unmodifiableMap(map));
    }

    /** Merges another library on top of this one (later definitions override earlier ones). */
    public ObjMaterialLibrary merge(ObjMaterialLibrary other) {
        if (other == null || other.materials.isEmpty()) {
            return this;
        }
        if (this.materials.isEmpty()) {
            return other;
        }
        Map<String, ObjMaterial> combined = new LinkedHashMap<>(this.materials);
        combined.putAll(other.materials);
        return new ObjMaterialLibrary(Collections.unmodifiableMap(combined));
    }

    /** Returns the named material, or {@code null} if not declared in this library. */
    public ObjMaterial get(String name) {
        return name == null ? null : materials.get(name);
    }

    /** All parsed materials keyed by material name. */
    public Map<String, ObjMaterial> materials() {
        return materials;
    }

    private static String extractTextureToken(String raw) {
        // MTL map_Kd may include optional flags like "-s 1 1 1" before the final path/slot token.
        String[] parts = raw.split("\\s+");
        return parts.length == 0 ? null : parts[parts.length - 1];
    }

    private static float[] parseFloats(String text, int count) {
        String[] parts = text.split("\\s+");
        if (parts.length < count) {
            return null;
        }
        float[] out = new float[count];
        try {
            for (int i = 0; i < count; i++) {
                out[i] = Float.parseFloat(parts[i]);
            }
            return out;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Float parseSingleFloat(String text) {
        try {
            return Float.parseFloat(text.split("\\s+")[0]);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static float clamp01(float v) {
        return v < 0.0f ? 0.0f : (v > 1.0f ? 1.0f : v);
    }

    private static int packArgb(float a, float r, float g, float b) {
        return (Math.round(a * 255.0f) << 24)
                | (Math.round(r * 255.0f) << 16)
                | (Math.round(g * 255.0f) << 8)
                | Math.round(b * 255.0f);
    }
}
