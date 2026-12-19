package com.itmecasey.barelycore.api.material;

import java.util.Objects;
import java.util.regex.Pattern;

/** Caller-owned item metadata used to generate material art and client assets. */
public record MaterialItem(String namespace, String id, String displayName, MaterialForm form, int color,
        int secondaryColor, MaterialEffect effect, int variant) {
    /** Sentinel indicating no secondary/accent color was supplied. */
    public static final int NO_SECONDARY_COLOR = -1;

    private static final Pattern RESOURCE_PART = Pattern.compile("[a-z0-9_.-]+(?:/[a-z0-9_.-]+)*");

    public MaterialItem {
        Objects.requireNonNull(namespace, "namespace");
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(displayName, "displayName");
        Objects.requireNonNull(form, "form");
        Objects.requireNonNull(effect, "effect");
        if (!RESOURCE_PART.matcher(namespace).matches() || namespace.indexOf('/') >= 0) {
            throw new IllegalArgumentException("Invalid resource namespace: " + namespace);
        }
        if (!RESOURCE_PART.matcher(id).matches() || id.indexOf('/') >= 0) throw new IllegalArgumentException("Invalid item id: " + id);
        if (displayName.isBlank()) throw new IllegalArgumentException("Display name must not be blank");
        if ((color & 0xFF000000) != 0) throw new IllegalArgumentException("Material color must be 24-bit RGB");
        if (secondaryColor != NO_SECONDARY_COLOR && (secondaryColor & 0xFF000000) != 0) {
            throw new IllegalArgumentException("Secondary material color must be 24-bit RGB or NO_SECONDARY_COLOR");
        }
    }

    /** Creates a static material item with {@link MaterialEffect#NONE}, no secondary color, and variant {@code 0}. */
    public MaterialItem(String namespace, String id, String displayName, MaterialForm form, int color) {
        this(namespace, id, displayName, form, color, NO_SECONDARY_COLOR, MaterialEffect.NONE, 0);
    }

    /** Creates a material item with an animation effect, no secondary color, and variant {@code 0}. */
    public MaterialItem(String namespace, String id, String displayName, MaterialForm form, int color, MaterialEffect effect) {
        this(namespace, id, displayName, form, color, NO_SECONDARY_COLOR, effect, 0);
    }

    /** Creates a material item with a secondary color, animation effect, and variant {@code 0}. */
    public MaterialItem(String namespace, String id, String displayName, MaterialForm form, int color,
            int secondaryColor, MaterialEffect effect) {
        this(namespace, id, displayName, form, color, secondaryColor, effect, 0);
    }

    /** Whether a secondary color (such as sapling log color, log heartwood, or seed accent) was supplied. */
    public boolean hasSecondaryColor() {
        return secondaryColor != NO_SECONDARY_COLOR;
    }

    /** Returns a copy of this material item with the given animation effect. */
    public MaterialItem withEffect(MaterialEffect effect) {
        return new MaterialItem(namespace, id, displayName, form, color, secondaryColor, effect, variant);
    }

    /** Returns a copy of this material item with the given 24-bit RGB secondary color. */
    public MaterialItem withSecondaryColor(int secondaryColor) {
        return new MaterialItem(namespace, id, displayName, form, color, secondaryColor, effect, variant);
    }

    /** Returns a copy of this material item with the given silhouette/texture variant index. */
    public MaterialItem withVariant(int variant) {
        return new MaterialItem(namespace, id, displayName, form, color, secondaryColor, effect, variant);
    }
}

