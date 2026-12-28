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

    /** Validates a {@code namespace:path} (or defaults bare paths to {@code minecraft:path}) and returns it normalized. */
    public static String parse(String id) {
        Objects.requireNonNull(id, "id");
        int colon = id.indexOf(':');
        if (colon < 0) {
            return resource("minecraft", id);
        }
        if (id.indexOf(':', colon + 1) >= 0) {
            throw new IllegalArgumentException("Invalid resource id: " + id);
        }
        return resource(id.substring(0, colon), id.substring(colon + 1));
    }

    /** Returns the namespace portion of a valid resource id. */
    public static String namespaceOf(String id) {
        String normalized = parse(id);
        return normalized.substring(0, normalized.indexOf(':'));
    }

    /** Returns the path portion of a valid resource id. */
    public static String pathOf(String id) {
        String normalized = parse(id);
        return normalized.substring(normalized.indexOf(':') + 1);
    }

    /** Replaces the path of a valid resource id, keeping its namespace. */
    public static String withPath(String id, String path) {
        return resource(namespaceOf(id), path);
    }

    /** Prepends {@code prefix} to the path of a valid resource id. */
    public static String withPrefix(String id, String prefix) {
        Objects.requireNonNull(prefix, "prefix");
        return resource(namespaceOf(id), prefix + pathOf(id));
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
