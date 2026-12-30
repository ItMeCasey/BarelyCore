package com.itmecasey.barelycore.api.model;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Lightweight, self-contained Wavefront {@code .obj} + {@code .mtl} parser and baker.
 *
 * <p>Supports {@code v}, {@code vt}, {@code vn}, {@code f} (triangles and quads, including negative relative indices),
 * {@code usemtl}, {@code mtllib}, {@code flip_v}, area-weighted smooth vertex normals, and automatic culling hints.
 * Produces an {@link ObjMesh} backed by flat primitive arrays for zero-allocation rendering after bake.</p>
 */
public final class ObjModelLoader {
    private static final float CULL_EPSILON = 1.0e-4f;

    private ObjModelLoader() {}

    /**
     * Parses a Wavefront {@code .obj} document with optional {@code .mtl} resolution.
     *
     * @param objSource   raw {@code .obj} text
     * @param mtlResolver maps a {@code mtllib} reference (e.g. {@code "hull.mtl"}) to its raw text, or {@code null}
     * @param options     parse/bake options ({@code flip_v}, automatic culling, smooth normals, wrapper texture slots)
     * @param errorLogger optional consumer receiving clean error/warning messages for missing files or malformed lines
     * @return baked {@link ObjMesh}
     */
    public static ObjMesh parse(String objSource, Function<String, String> mtlResolver,
                                ObjParseOptions options, Consumer<String> errorLogger) {
        if (objSource == null || objSource.isBlank()) {
            report(errorLogger, null, "OBJ source is empty");
            return ObjMesh.EMPTY;
        }
        ObjParseOptions opts = options == null ? ObjParseOptions.defaults() : options;
        List<String> warnings = new ArrayList<>();
        Consumer<String> warn = msg -> report(errorLogger, warnings, msg);

        FloatList rawPos = new FloatList();
        FloatList rawUv = new FloatList();
        FloatList rawNorm = new FloatList();
        List<String> mtllibs = new ArrayList<>();
        ObjMaterialLibrary library = ObjMaterialLibrary.EMPTY;

        List<RawFace> faces = new ArrayList<>();
        String currentMtl = "default";

        String[] lines = objSource.split("\\r?\\n");
        for (int lineIdx = 0; lineIdx < lines.length; lineIdx++) {
            String line = lines[lineIdx].trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            int space = line.indexOf(' ');
            if (space < 0) {
                continue;
            }
            String token = line.substring(0, space);
            String body = line.substring(space + 1).trim();
            switch (token) {
                case "v" -> {
                    if (!parseTuple(body, rawPos, 3)) {
                        warn.accept("Invalid vertex on OBJ line " + (lineIdx + 1) + ": " + body);
                    }
                }
                case "vt" -> {
                    String[] parts = body.split("\\s+");
                    if (parts.length >= 2) {
                        try {
                            float u = Float.parseFloat(parts[0]);
                            float v = Float.parseFloat(parts[1]);
                            rawUv.add(u);
                            rawUv.add(opts.flipV() ? 1.0f - v : v);
                        } catch (NumberFormatException e) {
                            warn.accept("Invalid UV on OBJ line " + (lineIdx + 1) + ": " + body);
                        }
                    } else {
                        warn.accept("Invalid UV on OBJ line " + (lineIdx + 1) + ": " + body);
                    }
                }
                case "vn" -> {
                    if (!parseTuple(body, rawNorm, 3)) {
                        warn.accept("Invalid normal on OBJ line " + (lineIdx + 1) + ": " + body);
                    }
                }
                case "mtllib" -> {
                    mtllibs.add(body);
                    if (mtlResolver != null) {
                        String mtlSource = mtlResolver.apply(body);
                        if (mtlSource == null) {
                            warn.accept("Missing MTL library '" + body + "'");
                        } else {
                            library = library.merge(ObjMaterialLibrary.parse(mtlSource, warn));
                        }
                    }
                }
                case "usemtl" -> currentMtl = body.isEmpty() ? "default" : body;
                case "f" -> {
                    RawFace face = parseFace(body, currentMtl, rawPos.size / 3, rawUv.size / 2, rawNorm.size / 3,
                            lineIdx + 1, warn);
                    if (face != null) {
                        faces.add(face);
                    }
                }
                default -> {
                    // Ignore o, g, s, etc. cleanly.
                }
            }
        }

        if (faces.isEmpty()) {
            return ObjMesh.EMPTY;
        }

        return bake(faces, rawPos, rawUv, rawNorm, library, opts, mtllibs, warnings, warn);
    }

    private static ObjMesh bake(List<RawFace> faces, FloatList rawPos, FloatList rawUv, FloatList rawNorm,
                                ObjMaterialLibrary library, ObjParseOptions opts,
                                List<String> mtllibs, List<String> warnings, Consumer<String> warn) {
        int faceCount = faces.size();
        int totalVertices = 0;
        for (int i = 0; i < faceCount; i++) {
            totalVertices += faces.get(i).count;
        }

        // Smooth normal accumulation per source position index (used when vn is absent and smoothNormals=true).
        float[] smoothAccum = null;
        if (opts.smoothNormals()) {
            smoothAccum = new float[rawPos.size];
            for (RawFace face : faces) {
                float fnx = faceNormalX(face, rawPos);
                float fny = faceNormalY(face, rawPos);
                float fnz = faceNormalZ(face, rawPos);
                for (int c = 0; c < face.count; c++) {
                    int pi = face.posIdx[c] * 3;
                    smoothAccum[pi] += fnx;
                    smoothAccum[pi + 1] += fny;
                    smoothAccum[pi + 2] += fnz;
                }
            }
            for (int i = 0; i < smoothAccum.length; i += 3) {
                normalizeInPlace(smoothAccum, i);
            }
        }

        float[] positions = new float[totalVertices * 3];
        float[] uvs = new float[totalVertices * 2];
        float[] normals = new float[totalVertices * 3];
        int[] faceOffsets = new int[faceCount];
        int[] faceVertexCounts = new int[faceCount];
        int[] faceColors = new int[faceCount];
        int[] faceMaterials = new int[faceCount];
        byte[] faceCull = new byte[faceCount];

        Map<String, Integer> matIndices = new LinkedHashMap<>();
        List<String> matNames = new ArrayList<>();
        List<String> matTextures = new ArrayList<>();
        List<Boolean> matEmissive = new ArrayList<>();
        List<Integer> matColors = new ArrayList<>();

        int vCursor = 0;
        for (int f = 0; f < faceCount; f++) {
            RawFace face = faces.get(f);
            Integer matIdx = matIndices.get(face.material);
            if (matIdx == null) {
                ObjMaterial mat = library.get(face.material);
                if (mat == null) {
                    if (!"default".equals(face.material)) {
                        warn.accept("Unknown material '" + face.material + "' referenced by OBJ face");
                    }
                    mat = ObjMaterial.DEFAULT;
                }
                String resolved = mat.resolveTexture(opts.textureSlots(), warn);
                matIdx = matNames.size();
                matIndices.put(face.material, matIdx);
                matNames.add(face.material);
                matTextures.add(resolved);
                matEmissive.add(mat.emissive());
                matColors.add(mat.colorArgb());
            }

            faceOffsets[f] = vCursor;
            faceVertexCounts[f] = face.count;
            faceMaterials[f] = matIdx;
            faceColors[f] = matColors.get(matIdx);

            float fnx = faceNormalX(face, rawPos);
            float fny = faceNormalY(face, rawPos);
            float fnz = faceNormalZ(face, rawPos);
            float flen = (float) Math.sqrt(fnx * fnx + fny * fny + fnz * fnz);
            float unitFx = flen > 1.0e-6f ? fnx / flen : 0.0f;
            float unitFy = flen > 1.0e-6f ? fny / flen : 1.0f;
            float unitFz = flen > 1.0e-6f ? fnz / flen : 0.0f;

            for (int c = 0; c < face.count; c++) {
                int pi = face.posIdx[c] * 3;
                float px = rawPos.data[pi];
                float py = rawPos.data[pi + 1];
                float pz = rawPos.data[pi + 2];
                int pOut = vCursor * 3;
                positions[pOut] = px;
                positions[pOut + 1] = py;
                positions[pOut + 2] = pz;

                int uvOut = vCursor * 2;
                int ti = face.uvIdx[c];
                if (ti >= 0) {
                    uvs[uvOut] = rawUv.data[ti * 2];
                    uvs[uvOut + 1] = rawUv.data[ti * 2 + 1];
                } else {
                    uvs[uvOut] = 0.0f;
                    uvs[uvOut + 1] = 0.0f;
                }

                int ni = face.normIdx[c];
                if (ni >= 0) {
                    float nx = rawNorm.data[ni * 3];
                    float ny = rawNorm.data[ni * 3 + 1];
                    float nz = rawNorm.data[ni * 3 + 2];
                    float nl = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
                    if (nl > 1.0e-6f) {
                        normals[pOut] = nx / nl;
                        normals[pOut + 1] = ny / nl;
                        normals[pOut + 2] = nz / nl;
                    } else {
                        normals[pOut] = unitFx;
                        normals[pOut + 1] = unitFy;
                        normals[pOut + 2] = unitFz;
                    }
                } else if (smoothAccum != null) {
                    normals[pOut] = smoothAccum[pi];
                    normals[pOut + 1] = smoothAccum[pi + 1];
                    normals[pOut + 2] = smoothAccum[pi + 2];
                } else {
                    normals[pOut] = unitFx;
                    normals[pOut + 1] = unitFy;
                    normals[pOut + 2] = unitFz;
                }
                vCursor++;
            }

            faceCull[f] = opts.automaticCulling()
                    ? computeCullDirection(positions, faceOffsets[f], face.count)
                    : (byte) ObjMesh.CULL_NONE;
        }

        boolean[] emissiveArr = new boolean[matEmissive.size()];
        for (int i = 0; i < emissiveArr.length; i++) {
            emissiveArr[i] = matEmissive.get(i);
        }

        return new ObjMesh(
                positions, uvs, normals,
                faceOffsets, faceVertexCounts, faceColors, faceMaterials, faceCull,
                matNames.toArray(new String[0]),
                matTextures.toArray(new String[0]),
                emissiveArr,
                opts.automaticCulling(),
                mtllibs,
                warnings
        );
    }

    private static RawFace parseFace(String body, String material, int posCount, int uvCount, int normCount,
                                     int lineNum, Consumer<String> warn) {
        String[] parts = body.split("\\s+");
        if (parts.length < 3) {
            warn.accept("Face on OBJ line " + lineNum + " has fewer than 3 vertices: " + body);
            return null;
        }
        if (parts.length > 4) {
            warn.accept("Face on OBJ line " + lineNum + " has " + parts.length
                    + " vertices; only triangles and quads are supported (triangulate n-gons)");
            return null;
        }
        int[] pIdx = new int[parts.length];
        int[] tIdx = new int[parts.length];
        int[] nIdx = new int[parts.length];
        for (int i = 0; i < parts.length; i++) {
            String[] seg = parts[i].split("/", -1);
            int p = parseIndex(seg[0], posCount);
            if (p < 0) {
                warn.accept("Out-of-range vertex index on OBJ line " + lineNum + ": " + parts[i]);
                return null;
            }
            pIdx[i] = p;
            tIdx[i] = (seg.length > 1 && !seg[1].isEmpty()) ? parseIndex(seg[1], uvCount) : -1;
            nIdx[i] = (seg.length > 2 && !seg[2].isEmpty()) ? parseIndex(seg[2], normCount) : -1;
        }
        return new RawFace(parts.length, pIdx, tIdx, nIdx, material);
    }

    private static int parseIndex(String token, int count) {
        try {
            int raw = Integer.parseInt(token);
            int idx = raw > 0 ? raw - 1 : count + raw;
            return (idx >= 0 && idx < count) ? idx : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private static boolean parseTuple(String body, FloatList dest, int expected) {
        String[] parts = body.split("\\s+");
        if (parts.length < expected) {
            return false;
        }
        try {
            for (int i = 0; i < expected; i++) {
                dest.add(Float.parseFloat(parts[i]));
            }
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private static float faceNormalX(RawFace f, FloatList pos) {
        int a = f.posIdx[0] * 3, b = f.posIdx[1] * 3, c = f.posIdx[2] * 3;
        float e1y = pos.data[b + 1] - pos.data[a + 1];
        float e1z = pos.data[b + 2] - pos.data[a + 2];
        float e2y = pos.data[c + 1] - pos.data[a + 1];
        float e2z = pos.data[c + 2] - pos.data[a + 2];
        return e1y * e2z - e1z * e2y;
    }

    private static float faceNormalY(RawFace f, FloatList pos) {
        int a = f.posIdx[0] * 3, b = f.posIdx[1] * 3, c = f.posIdx[2] * 3;
        float e1z = pos.data[b + 2] - pos.data[a + 2];
        float e1x = pos.data[b] - pos.data[a];
        float e2z = pos.data[c + 2] - pos.data[a + 2];
        float e2x = pos.data[c] - pos.data[a];
        return e1z * e2x - e1x * e2z;
    }

    private static float faceNormalZ(RawFace f, FloatList pos) {
        int a = f.posIdx[0] * 3, b = f.posIdx[1] * 3, c = f.posIdx[2] * 3;
        float e1x = pos.data[b] - pos.data[a];
        float e1y = pos.data[b + 1] - pos.data[a + 1];
        float e2x = pos.data[c] - pos.data[a];
        float e2y = pos.data[c + 1] - pos.data[a + 1];
        return e1x * e2y - e1y * e2x;
    }

    private static byte computeCullDirection(float[] positions, int vertexOffset, int count) {
        boolean allMinX = true, allMaxX = true;
        boolean allMinY = true, allMaxY = true;
        boolean allMinZ = true, allMaxZ = true;
        for (int i = 0; i < count; i++) {
            int p = (vertexOffset + i) * 3;
            float x = positions[p], y = positions[p + 1], z = positions[p + 2];
            allMinX &= Math.abs(x) <= CULL_EPSILON;
            allMaxX &= Math.abs(x - 1.0f) <= CULL_EPSILON;
            allMinY &= Math.abs(y) <= CULL_EPSILON;
            allMaxY &= Math.abs(y - 1.0f) <= CULL_EPSILON;
            allMinZ &= Math.abs(z) <= CULL_EPSILON;
            allMaxZ &= Math.abs(z - 1.0f) <= CULL_EPSILON;
        }
        if (allMinY) return ObjMesh.CULL_DOWN;
        if (allMaxY) return ObjMesh.CULL_UP;
        if (allMinZ) return ObjMesh.CULL_NORTH;
        if (allMaxZ) return ObjMesh.CULL_SOUTH;
        if (allMinX) return ObjMesh.CULL_WEST;
        if (allMaxX) return ObjMesh.CULL_EAST;
        return ObjMesh.CULL_NONE;
    }

    private static void normalizeInPlace(float[] arr, int idx) {
        float x = arr[idx], y = arr[idx + 1], z = arr[idx + 2];
        float len = (float) Math.sqrt(x * x + y * y + z * z);
        if (len > 1.0e-6f) {
            arr[idx] = x / len;
            arr[idx + 1] = y / len;
            arr[idx + 2] = z / len;
        }
    }

    private static void report(Consumer<String> errorLogger, List<String> warnings, String message) {
        if (warnings != null) {
            warnings.add(message);
        }
        if (errorLogger != null) {
            errorLogger.accept(message);
        }
    }

    private static final class RawFace {
        final int count;
        final int[] posIdx;
        final int[] uvIdx;
        final int[] normIdx;
        final String material;

        RawFace(int count, int[] posIdx, int[] uvIdx, int[] normIdx, String material) {
            this.count = count;
            this.posIdx = posIdx;
            this.uvIdx = uvIdx;
            this.normIdx = normIdx;
            this.material = material;
        }
    }

    private static final class FloatList {
        float[] data = new float[64];
        int size = 0;

        void add(float v) {
            if (size == data.length) {
                float[] next = new float[data.length * 2];
                System.arraycopy(data, 0, next, 0, size);
                data = next;
            }
            data[size++] = v;
        }
    }
}
