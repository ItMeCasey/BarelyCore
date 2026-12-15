package com.itmecasey.barelycore.api.registration;

import java.util.Objects;

/** Namespace/path validation and conventional translation keys shared by content registries. */
public final class ResourceIds {
    private ResourceIds() {}

    /** Validates a Minecraft resource location and returns it in {@code namespace:path} form. */
    public static String resource(String namespace, String path) {
        Objects.requireNonNull(namespace, "namespace");
        Objects.requireNonNull(path, "path");
        if (!namespace.matches("[a-z0-9_.-]+")) throw new IllegalArgumentException("Invalid resource namespace: " + namespace);
        if (!path.matches("[a-z0-9/._-]+") || path.startsWith("/") || path.endsWith("/") || path.contains("..")) {
            throw new IllegalArgumentException("Invalid resource path: " + path);
        }
        return namespace + ":" + path;
    }

    public static String itemTranslationKey(String namespace, String path) {
        return translation("item", namespace, path);
    }

    public static String blockTranslationKey(String namespace, String path) {
        return translation("block", namespace, path);
    }

    public static String fluidTranslationKey(String namespace, String path) {
        return translation("fluid", namespace, path);
    }

    public static String tooltipTranslationKey(String namespace, String path) {
        return translation("tooltip", namespace, path);
    }

    private static String translation(String kind, String namespace, String path) {
        resource(namespace, path);
        return kind + "." + namespace + "." + path.replace('/', '.');
    }
}
