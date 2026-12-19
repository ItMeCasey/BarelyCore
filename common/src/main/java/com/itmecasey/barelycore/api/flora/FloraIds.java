package com.itmecasey.barelycore.api.flora;

import java.util.Objects;
import java.util.regex.Pattern;

/** Package-private validation helpers for the flora builders. */
final class FloraIds {
    private static final Pattern PART = Pattern.compile("[a-z0-9_.-]+");

    private FloraIds() { }

    static String validateNamespace(String namespace) {
        Objects.requireNonNull(namespace, "namespace");
        if (!PART.matcher(namespace).matches()) {
            throw new IllegalArgumentException("Invalid resource namespace: " + namespace);
        }
        return namespace;
    }

    static String validateId(String id, String field) {
        Objects.requireNonNull(id, field);
        if (!PART.matcher(id).matches()) {
            throw new IllegalArgumentException("Invalid " + field + ": " + id);
        }
        return id;
    }

    static String validateDisplayName(String name) {
        Objects.requireNonNull(name, "displayName");
        if (name.isBlank()) throw new IllegalArgumentException("Display name must not be blank");
        return name;
    }

    static int validateRgb(int rgb, String field) {
        if ((rgb & 0xFF000000) != 0) {
            throw new IllegalArgumentException(field + " must be 24-bit RGB");
        }
        return rgb;
    }
}
