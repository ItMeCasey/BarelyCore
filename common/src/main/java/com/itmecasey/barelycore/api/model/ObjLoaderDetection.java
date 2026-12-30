package com.itmecasey.barelycore.api.model;

import java.util.Locale;
import java.util.Objects;
import java.util.function.Predicate;

/**
 * Detects whether a native or third-party Wavefront {@code .obj} model loader is available in the runtime
 * so Barely Core automatically defers to it and only falls back to its built-in loader when needed.
 */
public final class ObjLoaderDetection {
    /** Well-known mod IDs that provide Wavefront {@code .obj} model loading on Fabric. */
    public static final String[] FABRIC_OBJ_LOADER_MODS = {
            "special-model-loader",
            "special_model_loader",
            "fabric-model-loading-obj"
    };

    private ObjLoaderDetection() {}

    /** Which {@code .obj} model loader backend should handle model loading. */
    public enum Backend {
        /** NeoForge's built-in {@code neoforge:obj} loader. */
        NEOFORGE_BUILTIN("neoforge:obj", false),
        /** Forge's built-in {@code forge:obj} loader. */
        FORGE_BUILTIN("forge:obj", false),
        /** An external Fabric {@code .obj} loader such as Special Model Loader. */
        FABRIC_EXTERNAL(null, false),
        /** Barely Core's lightweight built-in fallback loader. */
        BARELYCORE_BUILTIN(null, true);

        private final String wrapperLoaderType;
        private final boolean fallback;

        Backend(String wrapperLoaderType, boolean fallback) {
            this.wrapperLoaderType = wrapperLoaderType;
            this.fallback = fallback;
        }

        /** The JSON {@code "loader"} string if this backend uses a loader-native model wrapper, or {@code null}. */
        public String wrapperLoaderType() {
            return wrapperLoaderType;
        }

        /** Whether Barely Core's own built-in {@link ObjModelLoader} should be used. */
        public boolean usesBarelyCoreFallback() {
            return fallback;
        }
    }

    /**
     * Picks the best available {@code .obj} backend for the current loader and installed mod set.
     *
     * @param loaderId    loader identifier ({@code "neoforge"}, {@code "forge"}, or {@code "fabric"})
     * @param isModLoaded predicate returning whether a mod ID is loaded in the current runtime
     * @return the backend to use; never {@code null}
     */
    public static Backend detect(String loaderId, Predicate<String> isModLoaded) {
        Objects.requireNonNull(isModLoaded, "isModLoaded");
        String normalized = loaderId == null ? "" : loaderId.trim().toLowerCase(Locale.ROOT);
        if ("neoforge".equals(normalized)) {
            return Backend.NEOFORGE_BUILTIN;
        }
        if ("forge".equals(normalized)) {
            return Backend.FORGE_BUILTIN;
        }
        if ("fabric".equals(normalized)) {
            for (String modId : FABRIC_OBJ_LOADER_MODS) {
                if (isModLoaded.test(modId)) {
                    return Backend.FABRIC_EXTERNAL;
                }
            }
        }
        return Backend.BARELYCORE_BUILTIN;
    }

    /** Returns {@code true} when Barely Core should activate its own built-in {@code .obj} loader. */
    public static boolean shouldUseFallback(String loaderId, Predicate<String> isModLoaded) {
        return detect(loaderId, isModLoaded).usesBarelyCoreFallback();
    }

    /** Returns the native wrapper JSON {@code "loader"} value if present, or {@code null}. */
    public static String nativeLoaderType(String loaderId, Predicate<String> isModLoaded) {
        return detect(loaderId, isModLoaded).wrapperLoaderType();
    }
}
