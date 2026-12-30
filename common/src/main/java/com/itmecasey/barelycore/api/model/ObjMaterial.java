package com.itmecasey.barelycore.api.model;

import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;

/**
 * An immutable material definition parsed from a Wavefront {@code .mtl} file.
 * Supports both {@code #slot} references (required by NeoForge/MC 26.3 {@code MaterialBaker.resolveSlot})
 * and direct resource locations (such as {@code mymod:block/hull}).
 */
public record ObjMaterial(String name, String diffuseMap, int colorArgb, boolean emissive) {
    /** Default white, non-emissive material with no texture map. */
    public static final ObjMaterial DEFAULT = new ObjMaterial("default", null, 0xFFFFFFFF, false);

    public ObjMaterial {
        Objects.requireNonNull(name, "name");
    }

    /** Returns {@code true} if {@link #diffuseMap()} is a {@code #slot} reference. */
    public boolean isSlotReference() {
        return diffuseMap != null && diffuseMap.startsWith("#") && diffuseMap.length() > 1;
    }

    /** Returns the slot name without the leading {@code #}, or {@code null} if not a slot reference. */
    public String slotName() {
        return isSlotReference() ? diffuseMap.substring(1) : null;
    }

    /**
     * Resolves {@link #diffuseMap()} to a concrete texture resource location string using the wrapper JSON's
     * {@code "textures"} map. Handles chained {@code #a -> #b} references safely with cycle detection.
     *
     * @param textureSlots wrapper JSON {@code "textures"} entries (keys without leading {@code #})
     * @param warnings     optional consumer receiving clear diagnostic messages when a slot is missing or cyclic
     * @return resolved texture resource location string, or {@code null} if absent/unresolved
     */
    public String resolveTexture(Map<String, String> textureSlots, Consumer<String> warnings) {
        if (diffuseMap == null || diffuseMap.isBlank()) {
            return null;
        }
        String current = diffuseMap.trim();
        if (!current.startsWith("#")) {
            return current;
        }
        if (textureSlots == null || textureSlots.isEmpty()) {
            if (warnings != null) {
                warnings.accept("Material '" + name + "' references texture slot '" + current
                        + "' but no wrapper texture slots were provided");
            }
            return null;
        }
        Set<String> visited = new HashSet<>();
        while (current.startsWith("#")) {
            String key = current.substring(1);
            if (key.isEmpty() || !visited.add(key)) {
                if (warnings != null) {
                    warnings.accept("Material '" + name + "' has cyclic or empty texture slot reference '"
                            + diffuseMap + "'");
                }
                return null;
            }
            String next = textureSlots.get(key);
            if (next == null) {
                next = textureSlots.get("#" + key);
            }
            if (next == null || next.isBlank()) {
                if (warnings != null) {
                    warnings.accept("Material '" + name + "' could not resolve texture slot '#" + key + "'");
                }
                return null;
            }
            current = next.trim();
        }
        return current;
    }
}
