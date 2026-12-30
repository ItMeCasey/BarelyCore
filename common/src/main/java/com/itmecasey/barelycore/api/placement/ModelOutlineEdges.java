package com.itmecasey.barelycore.api.placement;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Computes the connected outer silhouette edges for a set of axis-aligned boxes (such as a multi-box
 * {@code VoxelShape} or connected multiblock preview). Internal faces where adjacent boxes meet are removed,
 * coplanar shared edges are cancelled out, and collinear outer segments are merged for a clean, seam-free outline.
 */
public final class ModelOutlineEdges {
    private static final double EPS = 1.0e-5;
    private static final int SCALE = 10_000;

    private ModelOutlineEdges() {}

    /** Axis-aligned box in local preview coordinates. */
    public record Box(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {}

    /** One outer silhouette line segment. */
    public record Edge(float x0, float y0, float z0, float x1, float y1, float z1) {}

    /**
     * Returns only the exposed outer silhouette edges of {@code boxes}.
     * Adjacent/overlapping coplanar faces cancel each other out so internal seams never render.
     */
    public static List<Edge> silhouette(List<Box> boxes) {
        if (boxes == null || boxes.isEmpty()) {
            return Collections.emptyList();
        }
        // Single box fast path: always 12 clean outer edges.
        if (boxes.size() == 1) {
            Box b = boxes.get(0);
            float x0 = (float) b.minX, y0 = (float) b.minY, z0 = (float) b.minZ;
            float x1 = (float) b.maxX, y1 = (float) b.maxY, z1 = (float) b.maxZ;
            return List.of(
                    new Edge(x0, y0, z0, x1, y0, z0), new Edge(x1, y0, z0, x1, y1, z0),
                    new Edge(x1, y1, z0, x0, y1, z0), new Edge(x0, y1, z0, x0, y0, z0),
                    new Edge(x0, y0, z1, x1, y0, z1), new Edge(x1, y0, z1, x1, y1, z1),
                    new Edge(x1, y1, z1, x0, y1, z1), new Edge(x0, y1, z1, x0, y0, z1),
                    new Edge(x0, y0, z0, x0, y0, z1), new Edge(x1, y0, z0, x1, y0, z1),
                    new Edge(x1, y1, z0, x1, y1, z1), new Edge(x0, y1, z0, x0, y1, z1)
            );
        }

        // Coordinate compression along each axis partitions space into disjoint atomic cells.
        double[] xs = collectCoords(boxes, 0);
        double[] ys = collectCoords(boxes, 1);
        double[] zs = collectCoords(boxes, 2);
        int nx = xs.length - 1;
        int ny = ys.length - 1;
        int nz = zs.length - 1;
        if (nx <= 0 || ny <= 0 || nz <= 0) {
            return Collections.emptyList();
        }

        boolean[][][] filled = new boolean[nx][ny][nz];
        for (Box b : boxes) {
            int ix0 = findStart(xs, b.minX);
            int ix1 = findEnd(xs, b.maxX);
            int iy0 = findStart(ys, b.minY);
            int iy1 = findEnd(ys, b.maxY);
            int iz0 = findStart(zs, b.minZ);
            int iz1 = findEnd(zs, b.maxZ);
            for (int ix = ix0; ix < ix1; ix++) {
                for (int iy = iy0; iy < iy1; iy++) {
                    for (int iz = iz0; iz < iz1; iz++) {
                        filled[ix][iy][iz] = true;
                    }
                }
            }
        }

        // Track exposed face boundary edges by canonical quantized undirected key.
        // An edge belongs to the outer silhouette only when the face-normal parity around it isn't flat/cancelled.
        Map<EdgeKey, Integer> edgeFaceCount = new HashMap<>();
        for (int ix = 0; ix < nx; ix++) {
            for (int iy = 0; iy < ny; iy++) {
                for (int iz = 0; iz < nz; iz++) {
                    if (!filled[ix][iy][iz]) {
                        continue;
                    }
                    double x0 = xs[ix], x1 = xs[ix + 1];
                    double y0 = ys[iy], y1 = ys[iy + 1];
                    double z0 = zs[iz], z1 = zs[iz + 1];
                    // Emit boundary edges only for faces NOT adjacent to another filled cell.
                    if (ix == 0 || !filled[ix - 1][iy][iz]) {
                        countFaceEdges(edgeFaceCount, x0, y0, z0, x0, y1, z0, x0, y1, z1, x0, y0, z1, 1);
                    }
                    if (ix == nx - 1 || !filled[ix + 1][iy][iz]) {
                        countFaceEdges(edgeFaceCount, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1, 2);
                    }
                    if (iy == 0 || !filled[ix][iy - 1][iz]) {
                        countFaceEdges(edgeFaceCount, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, 4);
                    }
                    if (iy == ny - 1 || !filled[ix][iy + 1][iz]) {
                        countFaceEdges(edgeFaceCount, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, 8);
                    }
                    if (iz == 0 || !filled[ix][iy][iz - 1]) {
                        countFaceEdges(edgeFaceCount, x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0, 16);
                    }
                    if (iz == nz - 1 || !filled[ix][iy][iz + 1]) {
                        countFaceEdges(edgeFaceCount, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, 32);
                    }
                }
            }
        }

        // Keep only edges that are NOT shared by two coplanar exposed faces of the exact same normal.
        // An XOR bitmask tracks per-normal parity: if two adjacent faces on the same plane share an edge,
        // that normal bit cancels to 0, leaving only true corners/silhouette edges!
        List<Edge> raw = new ArrayList<>();
        for (Map.Entry<EdgeKey, Integer> entry : edgeFaceCount.entrySet()) {
            if (entry.getValue() != 0) {
                EdgeKey k = entry.getKey();
                raw.add(new Edge(
                        k.x0 / (float) SCALE, k.y0 / (float) SCALE, k.z0 / (float) SCALE,
                        k.x1 / (float) SCALE, k.y1 / (float) SCALE, k.z1 / (float) SCALE
                ));
            }
        }
        return mergeCollinear(raw);
    }

    private static void countFaceEdges(Map<EdgeKey, Integer> map,
                                       double x0, double y0, double z0,
                                       double x1, double y1, double z1,
                                       double x2, double y2, double z2,
                                       double x3, double y3, double z3,
                                       int faceBit) {
        xorEdge(map, x0, y0, z0, x1, y1, z1, faceBit);
        xorEdge(map, x1, y1, z1, x2, y2, z2, faceBit);
        xorEdge(map, x2, y2, z2, x3, y3, z3, faceBit);
        xorEdge(map, x3, y3, z3, x0, y0, z0, faceBit);
    }

    private static void xorEdge(Map<EdgeKey, Integer> map,
                                double ax, double ay, double az,
                                double bx, double by, double bz,
                                int faceBit) {
        int x0 = quant(ax), y0 = quant(ay), z0 = quant(az);
        int x1 = quant(bx), y1 = quant(by), z1 = quant(bz);
        EdgeKey key = EdgeKey.canonical(x0, y0, z0, x1, y1, z1);
        map.merge(key, faceBit, (oldVal, bit) -> oldVal ^ bit);
    }

    private static List<Edge> mergeCollinear(List<Edge> edges) {
        if (edges.size() <= 1) {
            return edges;
        }
        // Group axis-aligned segments by (axis, fixed1, fixed2) and merge touching intervals.
        Map<LineGroup, List<float[]>> groups = new HashMap<>();
        List<Edge> result = new ArrayList<>();
        for (Edge e : edges) {
            boolean dx = Math.abs(e.x1 - e.x0) > EPS;
            boolean dy = Math.abs(e.y1 - e.y0) > EPS;
            boolean dz = Math.abs(e.z1 - e.z0) > EPS;
            if (dx && !dy && !dz) {
                LineGroup g = new LineGroup(0, quant(e.y0), quant(e.z0));
                groups.computeIfAbsent(g, k -> new ArrayList<>())
                        .add(new float[]{Math.min(e.x0, e.x1), Math.max(e.x0, e.x1)});
            } else if (!dx && dy && !dz) {
                LineGroup g = new LineGroup(1, quant(e.x0), quant(e.z0));
                groups.computeIfAbsent(g, k -> new ArrayList<>())
                        .add(new float[]{Math.min(e.y0, e.y1), Math.max(e.y0, e.y1)});
            } else if (!dx && !dy && dz) {
                LineGroup g = new LineGroup(2, quant(e.x0), quant(e.y0));
                groups.computeIfAbsent(g, k -> new ArrayList<>())
                        .add(new float[]{Math.min(e.z0, e.z1), Math.max(e.z0, e.z1)});
            } else {
                result.add(e);
            }
        }
        for (Map.Entry<LineGroup, List<float[]>> entry : groups.entrySet()) {
            LineGroup g = entry.getKey();
            List<float[]> segs = entry.getValue();
            segs.sort(Comparator.comparingDouble(a -> a[0]));
            float s0 = segs.get(0)[0];
            float s1 = segs.get(0)[1];
            for (int i = 1; i < segs.size(); i++) {
                float[] cur = segs.get(i);
                if (cur[0] <= s1 + EPS) {
                    s1 = Math.max(s1, cur[1]);
                } else {
                    result.add(fromGroup(g, s0, s1));
                    s0 = cur[0];
                    s1 = cur[1];
                }
            }
            result.add(fromGroup(g, s0, s1));
        }
        return List.copyOf(result);
    }

    private static Edge fromGroup(LineGroup g, float a, float b) {
        float c1 = g.c1 / (float) SCALE;
        float c2 = g.c2 / (float) SCALE;
        return switch (g.axis) {
            case 0 -> new Edge(a, c1, c2, b, c1, c2);
            case 1 -> new Edge(c1, a, c2, c1, b, c2);
            default -> new Edge(c1, c2, a, c1, c2, b);
        };
    }

    private static double[] collectCoords(List<Box> boxes, int axis) {
        double[] raw = new double[boxes.size() * 2];
        for (int i = 0; i < boxes.size(); i++) {
            Box b = boxes.get(i);
            raw[i * 2] = axis == 0 ? b.minX : (axis == 1 ? b.minY : b.minZ);
            raw[i * 2 + 1] = axis == 0 ? b.maxX : (axis == 1 ? b.maxY : b.maxZ);
        }
        java.util.Arrays.sort(raw);
        int count = 0;
        for (double v : raw) {
            if (count == 0 || v - raw[count - 1] > EPS) {
                raw[count++] = v;
            }
        }
        return java.util.Arrays.copyOf(raw, count);
    }

    private static int findStart(double[] coords, double v) {
        for (int i = 0; i < coords.length - 1; i++) {
            if (Math.abs(coords[i] - v) <= EPS) {
                return i;
            }
        }
        return 0;
    }

    private static int findEnd(double[] coords, double v) {
        for (int i = 1; i < coords.length; i++) {
            if (Math.abs(coords[i] - v) <= EPS) {
                return i;
            }
        }
        return coords.length - 1;
    }

    private static int quant(double v) {
        return (int) Math.round(v * SCALE);
    }

    private record LineGroup(int axis, int c1, int c2) {}

    private record EdgeKey(int x0, int y0, int z0, int x1, int y1, int z1) {
        static EdgeKey canonical(int ax, int ay, int az, int bx, int by, int bz) {
            if (ax < bx || (ax == bx && (ay < by || (ay == by && az <= bz)))) {
                return new EdgeKey(ax, ay, az, bx, by, bz);
            }
            return new EdgeKey(bx, by, bz, ax, ay, az);
        }
    }
}
