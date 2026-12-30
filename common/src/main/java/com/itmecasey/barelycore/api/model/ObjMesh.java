package com.itmecasey.barelycore.api.model;

import java.util.List;

/**
 * Baked Wavefront {@code .obj} mesh stored in flat primitive arrays so reading geometry at render time
 * performs zero heap allocations.
 *
 * <p>Every face holds either 3 vertices (triangle) or 4 vertices (quad). Call {@link #quadVertex(int, int)}
 * to iterate any face as a Minecraft 4-corner quad (for triangles, corner 3 repeats vertex 2).</p>
 */
public final class ObjMesh {
    public static final int CULL_NONE = -1;
    public static final int CULL_DOWN = 0;
    public static final int CULL_UP = 1;
    public static final int CULL_NORTH = 2;
    public static final int CULL_SOUTH = 3;
    public static final int CULL_WEST = 4;
    public static final int CULL_EAST = 5;

    public static final ObjMesh EMPTY = new ObjMesh(
            new float[0], new float[0], new float[0],
            new int[0], new int[0], new int[0], new int[0], new byte[0],
            new String[0], new String[0], new boolean[0],
            true, List.of(), List.of());

    private final float[] positions;
    private final float[] uvs;
    private final float[] normals;
    private final int[] faceOffsets;
    private final int[] faceVertexCounts;
    private final int[] faceColors;
    private final int[] faceMaterials;
    private final byte[] faceCull;
    private final String[] materialNames;
    private final String[] resolvedTextures;
    private final boolean[] materialEmissive;
    private final boolean automaticCulling;
    private final List<String> mtllibs;
    private final List<String> warnings;
    private final int vertexCount;

    ObjMesh(float[] positions, float[] uvs, float[] normals,
            int[] faceOffsets, int[] faceVertexCounts, int[] faceColors, int[] faceMaterials, byte[] faceCull,
            String[] materialNames, String[] resolvedTextures, boolean[] materialEmissive,
            boolean automaticCulling, List<String> mtllibs, List<String> warnings) {
        this.positions = positions;
        this.uvs = uvs;
        this.normals = normals;
        this.faceOffsets = faceOffsets;
        this.faceVertexCounts = faceVertexCounts;
        this.faceColors = faceColors;
        this.faceMaterials = faceMaterials;
        this.faceCull = faceCull;
        this.materialNames = materialNames;
        this.resolvedTextures = resolvedTextures;
        this.materialEmissive = materialEmissive;
        this.automaticCulling = automaticCulling;
        this.mtllibs = List.copyOf(mtllibs);
        this.warnings = List.copyOf(warnings);
        this.vertexCount = positions.length / 3;
    }

    public boolean isEmpty() {
        return faceVertexCounts.length == 0;
    }

    public int faceCount() {
        return faceVertexCounts.length;
    }

    public int vertexCount() {
        return vertexCount;
    }

    public boolean automaticCulling() {
        return automaticCulling;
    }

    /** Referenced {@code mtllib} filenames from the source {@code .obj}. */
    public List<String> mtllibs() {
        return mtllibs;
    }

    /** Diagnostic messages produced during parsing/material resolution (empty when clean). */
    public List<String> warnings() {
        return warnings;
    }

    /** Vertex count for a face (3 for triangle, 4 for quad). */
    public int faceVertexCount(int face) {
        return faceVertexCounts[face];
    }

    /**
     * Returns the flat vertex index for corner {@code 0..3} of {@code face}.
     * On triangle faces, corner {@code 3} repeats vertex {@code 2} so callers can emit directly as a quad.
     */
    public int quadVertex(int face, int corner) {
        int count = faceVertexCounts[face];
        return faceOffsets[face] + (corner >= count ? count - 1 : corner);
    }

    public float posX(int vertex) {
        return positions[vertex * 3];
    }

    public float posY(int vertex) {
        return positions[vertex * 3 + 1];
    }

    public float posZ(int vertex) {
        return positions[vertex * 3 + 2];
    }

    public float u(int vertex) {
        return uvs[vertex * 2];
    }

    public float v(int vertex) {
        return uvs[vertex * 2 + 1];
    }

    public float normalX(int vertex) {
        return normals[vertex * 3];
    }

    public float normalY(int vertex) {
        return normals[vertex * 3 + 1];
    }

    public float normalZ(int vertex) {
        return normals[vertex * 3 + 2];
    }

    /** Packed ARGB tint color for the face's material. */
    public int faceColor(int face) {
        return faceColors[face];
    }

    /** Material name for the face, or {@code "default"}. */
    public String faceMaterial(int face) {
        return materialNames[faceMaterials[face]];
    }

    /** Resolved texture resource location string for the face, or {@code null} if unresolved. */
    public String faceTexture(int face) {
        return resolvedTextures[faceMaterials[face]];
    }

    /** Whether the face's material is marked emissive ({@code Ke > 0}). */
    public boolean faceEmissive(int face) {
        return materialEmissive[faceMaterials[face]];
    }

    /** Face culling hint: {@link #CULL_NONE} or {@code CULL_DOWN..CULL_EAST} matching Minecraft's {@code Direction} 3D index. */
    public int faceCull(int face) {
        return faceCull[face];
    }

    /**
     * Emits all faces of this mesh to a zero-allocation quad consumer callback.
     */
    public void forEachQuad(QuadConsumer consumer) {
        int faces = faceVertexCounts.length;
        for (int f = 0; f < faces; f++) {
            int mat = faceMaterials[f];
            consumer.accept(f, faceCull[f], faceColors[f], resolvedTextures[mat], materialEmissive[mat]);
        }
    }

    /** Callback for zero-allocation iteration over baked faces. */
    @FunctionalInterface
    public interface QuadConsumer {
        void accept(int faceIndex, int cullDirection, int colorArgb, String texture, boolean emissive);
    }
}
