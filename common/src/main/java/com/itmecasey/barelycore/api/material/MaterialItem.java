package com.itmecasey.barelycore.api.material;

import java.util.Objects;
import java.util.regex.Pattern;

/** Caller-owned item metadata used to generate material art and client assets. */
public record MaterialItem(String namespace, String id, String displayName, MaterialForm form, int color) {
    private static final Pattern RESOURCE_PART = Pattern.compile("[a-z0-9_.-]+(?:/[a-z0-9_.-]+)*");

    public MaterialItem {
        Objects.requireNonNull(namespace, "namespace");
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(displayName, "displayName");
        Objects.requireNonNull(form, "form");
        if (!RESOURCE_PART.matcher(namespace).matches() || namespace.indexOf('/') >= 0) {
            throw new IllegalArgumentException("Invalid resource namespace: " + namespace);
        }
        if (!RESOURCE_PART.matcher(id).matches() || id.indexOf('/') >= 0) throw new IllegalArgumentException("Invalid item id: " + id);
        if (displayName.isBlank()) throw new IllegalArgumentException("Display name must not be blank");
        if ((color & 0xFF000000) != 0) throw new IllegalArgumentException("Material color must be 24-bit RGB");
    }
}

