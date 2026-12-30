package com.itmecasey.barelycore.api.model;

import java.util.Collections;
import java.util.Map;

/**
 * Configuration options for {@link ObjModelLoader}.
 *
 * @param flipV            flips texture V coordinate ({@code 1.0f - v}) for Minecraft's top-down UV convention
 * @param automaticCulling computes a face culling hint for axis-aligned boundary faces
 * @param smoothNormals    computes area-weighted smooth vertex normals when a vertex has no explicit {@code vn}
 * @param textureSlots     wrapper JSON {@code "textures"} map used to resolve {@code #slot} references in {@code .mtl}
 */
public record ObjParseOptions(boolean flipV, boolean automaticCulling, boolean smoothNormals,
                              Map<String, String> textureSlots) {
    public ObjParseOptions {
        textureSlots = textureSlots == null ? Collections.emptyMap() : Map.copyOf(textureSlots);
    }

    /** Standard Minecraft defaults: {@code flipV=true}, {@code automaticCulling=true}, {@code smoothNormals=true}. */
    public static ObjParseOptions defaults() {
        return new ObjParseOptions(true, true, true, Collections.emptyMap());
    }

    /** Returns a copy with the given wrapper JSON texture slot map. */
    public ObjParseOptions withTextureSlots(Map<String, String> slots) {
        return new ObjParseOptions(flipV, automaticCulling, smoothNormals, slots);
    }

    /** Returns a copy with {@code flip_v} toggled. */
    public ObjParseOptions withFlipV(boolean flip) {
        return new ObjParseOptions(flip, automaticCulling, smoothNormals, textureSlots);
    }

    /** Returns a copy with automatic culling toggled. */
    public ObjParseOptions withAutomaticCulling(boolean cull) {
        return new ObjParseOptions(flipV, cull, smoothNormals, textureSlots);
    }

    /** Returns a copy with smooth vertex normals toggled. */
    public ObjParseOptions withSmoothNormals(boolean smooth) {
        return new ObjParseOptions(flipV, automaticCulling, smooth, textureSlots);
    }
}
