package com.itmecasey.barelycore.api.pipe;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Where everything in a pipe block is drawn, in pixels: a single pipe, or a bundle of pipes that share the block.
 * Barely Pipes and Barely Storage both draw their pipes from this.
 *
 * <p>Pipes are 2 pixel arms that meet in 3 pixel cores, and neighboring pipes sit 3 pixels apart.
 * A pipe has no fixed place in the bundle. Instead, for each face, the pipes connected through that
 * face are sorted (by lane) and spread over the face in a small pattern; a pipe's arm toward that
 * face sits at its spot in the pattern. Because the bundle on the other side sees the same pipes
 * connected through the shared face and sorts them the same way, the arms of two neighbors always
 * line up, whatever else either bundle holds.
 *
 * <p>A pipe that runs straight keeps the same spot on both ends and needs no node. A core,
 * the node, shows where a pipe turns, splits or ends. A
 * pipe whose arms sit at different spots (it turns, or it changes position because the set of
 * pipes around it changes) cannot be joined by one core, so every such spot goes into one
 * junction box drawn around them. That box is the bundle's junction; it covers only the spots
 * involved, so a straight pipe beside it keeps its own core.
 *
 * <p>Where pipes meet a machine, the face gets one shared plate, and each pipe that attaches there
 * gets a small plug at its spot.
 */
public final class PipeLayout {
    /** Width of a pipe arm. */
    public static final double PIPE_SIZE = 2.0;
    /** Width of a pipe core, and the size of one junction cell. */
    public static final double CORE_SIZE = 3.0;
    /** Distance between the centers of two neighboring pipes. */
    public static final double STEP = 3.0;
    /** Width of the plate where pipes meet a machine. */
    public static final double PLATE_SIZE = 11.0;
    /** Width of the inner raised part of that plate. */
    public static final double PLATE_INNER_SIZE = 7.0;
    /** How far each layer of the plate stands off the block face. */
    public static final double PLATE_LAYER = 0.5;
    /** Width of a pipe's plug on the plate. */
    public static final double PLUG_SIZE = 3.0;
    /** How deep a plug reaches into the block. */
    public static final double PLUG_DEPTH = 4.0;

    /** The lane of a piece that belongs to no single pipe. */
    public static final int NO_LANE = -1;
    /** How far from the block face a pipe's arm stops below a side part, inside the part. */
    public static final double PART_DEPTH = 1.0;

    /** The spots on a face, by how many pipes share it; see {@link #spot(int, int)}. */
    private static final int[][] GRID = {
        {0, 0}, {0, -1}, {-1, 0}, {0, 1}, {1, 0}, {1, -1}, {-1, -1}, {-1, 1}, {1, 1},
    };

    /** What a piece of the bundle is, which decides how it is textured. */
    public enum Kind {
        /** The core of a pipe that has a single spot. */
        CORE,
        /** The middle of a pipe that runs straight through: as thick as its arms, with no node. */
        MIDDLE,
        /** A pipe's arm toward one face. */
        ARM,
        /** The shared box around the spots of pipes that change position. */
        JUNCTION,
        /** A layer of the plate on a face that meets a machine. */
        PLATE,
        /** A pipe's plug on that plate. */
        PLUG,
    }

    /**
     * One box of the bundle.
     *
     * @param kind what it is
     * @param box  where it is
     * @param lane the lane of the pipe it belongs to, or {@link #NO_LANE} for the junction and plates
     * @param face the face an arm, plate or plug points to, or {@code null}
     * @param axis the axis a pipe piece runs along (0 x, 1 y, 2 z), or -1 when it has none
     */
    public record Piece(Kind kind, PipeBox box, int lane, PipeFace face, int axis) {
    }

    /** What a bundle holds and where it goes. A lane is a pipe's number in the bundle, 0 and up; the order of lanes is the order of pipes. */
    public interface Source {
        /** The lanes that hold a pipe, lowest first. */
        List<Integer> lanes();

        /** Whether the pipe in a lane has an arm toward a face. */
        boolean connected(int lane, PipeFace face);

        /** Whether that arm ends at a machine, so the face gets a plate and the pipe a plug. */
        boolean machine(int lane, PipeFace face);

        /**
         * Whether a side part sits on the face. The arm toward it stops inside the part, and there is no plate or plug.
         * Only one lane should be connected there.
         */
        default boolean part(PipeFace face) {
            return false;
        }
    }

    /** A spot in the bundle, counted in steps from the center along x, y and z. */
    private record Cell(int x, int y, int z) {
        double centerX() {
            return 8.0 + STEP * x;
        }

        double centerY() {
            return 8.0 + STEP * y;
        }

        double centerZ() {
            return 8.0 + STEP * z;
        }
    }

    private final List<Piece> pieces;

    private PipeLayout(List<Piece> pieces) {
        this.pieces = List.copyOf(pieces);
    }

    /** Every piece to draw, in a stable order. */
    public List<Piece> pieces() {
        return pieces;
    }

    /** Lays out a pipe block from its pipes and connections. */
    public static PipeLayout of(Source bundle) {
        List<Integer> pipes = List.copyOf(bundle.lanes());
        Map<Integer, Map<PipeFace, Cell>> arms = new HashMap<>();
        for (Integer lane : pipes) {
            arms.put(lane, new EnumMap<>(PipeFace.class));
        }
        // Spread the pipes connected through each face over that face.
        for (PipeFace face : PipeFace.values()) {
            List<Integer> through = new ArrayList<>();
            for (Integer lane : pipes) {
                if (bundle.connected(lane, face)) {
                    through.add(lane);
                }
            }
            for (int i = 0; i < through.size(); i++) {
                arms.get(through.get(i)).put(face, onAxis(spot(i, through.size()), axisOf(face)));
            }
        }

        // Each pipe's spots: one per distinct arm position, or its idle spot when it has no arms.
        int mainAxis = mainAxis(bundle, pipes);
        Map<Integer, Set<Cell>> spots = new HashMap<>();
        for (int i = 0; i < pipes.size(); i++) {
            Integer lane = pipes.get(i);
            Set<Cell> cells = new LinkedHashSet<>(arms.get(lane).values());
            if (cells.isEmpty()) {
                cells.add(onAxis(spot(i, pipes.size()), mainAxis));
            }
            spots.put(lane, cells);
        }

        // The junction covers every spot of a pipe that moves, plus any spot two still pipes share.
        List<Cell> junctionCells = new ArrayList<>();
        Map<Cell, Integer> taken = new HashMap<>();
        for (Integer lane : pipes) {
            Set<Cell> cells = spots.get(lane);
            if (cells.size() > 1) {
                junctionCells.addAll(cells);
            } else {
                Cell cell = cells.iterator().next();
                if (taken.putIfAbsent(cell, lane) != null) {
                    junctionCells.add(cell);
                }
            }
        }
        PipeBox junction = junctionCells.isEmpty() ? null : cellBounds(junctionCells);

        List<Piece> pieces = new ArrayList<>();
        if (junction != null) {
            pieces.add(new Piece(Kind.JUNCTION, junction, NO_LANE, null, -1));
        }
        for (Integer lane : pipes) {
            Set<Cell> cells = spots.get(lane);
            if (cells.size() == 1) {
                PipeBox core = cube(cells.iterator().next(), CORE_SIZE);
                if (junction == null || !inside(core, junction)) {
                    int axis = runningAxis(arms.get(lane).keySet());
                    // A node marks a corner, a split, a dead end or a lone pipe. A straight pipe just carries on.
                    boolean straight = axis >= 0 && arms.get(lane).size() == 2;
                    pieces.add(straight ? new Piece(Kind.MIDDLE, middle(cells.iterator().next(), axis), lane, null, axis)
                            : new Piece(Kind.CORE, core, lane, null, axis));
                }
            }
            for (Map.Entry<PipeFace, Cell> arm : arms.get(lane).entrySet()) {
                pieces.add(new Piece(Kind.ARM, arm(arm.getValue(), arm.getKey(), bundle.part(arm.getKey()) ? PART_DEPTH : 0.0), lane, arm.getKey(), axisOf(arm.getKey())));
            }
        }
        for (PipeFace face : PipeFace.values()) {
            boolean plated = false;
            for (Integer lane : pipes) {
                if (!bundle.part(face) && bundle.connected(lane, face) && bundle.machine(lane, face)) {
                    pieces.add(new Piece(Kind.PLUG, plug(arms.get(lane).get(face), face), lane, face, axisOf(face)));
                    plated = true;
                }
            }
            if (plated) {
                pieces.add(new Piece(Kind.PLATE, plate(face, PLATE_SIZE, 0.0), NO_LANE, face, axisOf(face)));
                pieces.add(new Piece(Kind.PLATE, plate(face, PLATE_INNER_SIZE, PLATE_LAYER), NO_LANE, face, axisOf(face)));
            }
        }
        return new PipeLayout(pieces);
    }

    /**
     * The boxes to use for the outline and collision: exactly the boxes that are drawn, so the
     * outline hugs every arm, core, junction, plate and plug.
     */
    public List<PipeBox> hitBoxes() {
        List<PipeBox> boxes = new ArrayList<>(pieces.size());
        for (Piece piece : pieces) {
            boxes.add(piece.box());
        }
        return boxes;
    }

    /** The arm of a pipe toward a face, as drawn, or {@code null} if it has none there. */
    public PipeBox armOf(int lane, PipeFace face) {
        for (Piece piece : pieces) {
            if (piece.kind() == Kind.ARM && piece.lane() == lane && piece.face() == face) {
                return piece.box();
            }
        }
        return null;
    }

    /** The plate on a face, or {@code null} if no pipe meets a machine there. */
    public PipeBox plateOf(PipeFace face) {
        for (Piece piece : pieces) {
            if (piece.kind() == Kind.PLATE && piece.face() == face) {
                return piece.box();
            }
        }
        return null;
    }

    /** How far from a drawn box a point may be and still count as on it (click points sit on the surface). */
    public static final double PICK_EPSILON = 0.05;

    /**
     * What a click hit.
     *
     * @param lane the lane of the pipe
     * @param face the face its arm or plug points to, or {@code null} for a core or the junction
     * @param kind the kind of piece that was hit ({@link Kind#PLATE} hits resolve to a plug)
     */
    public record Pick(int lane, PipeFace face, Kind kind) {
    }

    /** Which piece wins when a point touches several: what you see in front first. */
    private static int rank(Kind kind) {
        return switch (kind) {
            case PLUG -> 0;
            case ARM -> 1;
            case CORE, MIDDLE -> 2;
            case JUNCTION -> 3;
            case PLATE -> 4;
        };
    }

    /**
     * The piece a point on the bundle's surface belongs to, using the drawn boxes. A plug beats an
     * arm, an arm beats a core, and a point on a plate belongs to the nearest plug on that plate.
     *
     * @return the pick, or {@code null} if the point is not on any piece
     */
    public Pick pick(double x, double y, double z) {
        Piece best = null;
        double bestDistance = Double.MAX_VALUE;
        for (Piece piece : pieces) {
            double distance = piece.box().distanceTo(x, y, z);
            if (distance > PICK_EPSILON) {
                continue;
            }
            if (best == null || rank(piece.kind()) < rank(best.kind())
                    || (rank(piece.kind()) == rank(best.kind()) && distance < bestDistance - 1.0e-9
                            && piece.lane() != NO_LANE)) {
                best = piece;
                bestDistance = distance;
            }
        }
        if (best == null) {
            return null;
        }
        switch (best.kind()) {
            case PLATE -> {
                Piece plug = nearestPiece(x, y, z, Kind.PLUG, best.face());
                return plug == null ? null : new Pick(plug.lane(), plug.face(), Kind.PLUG);
            }
            case JUNCTION -> {
                Piece near = nearestPiece(x, y, z, null, null);
                return near == null ? null : new Pick(near.lane(), near.face(), Kind.JUNCTION);
            }
            default -> {
                return new Pick(best.lane(), best.face(), best.kind());
            }
        }
    }

    /** The pick of a ray through the bundle: the first drawn box it enters, or {@code null} if it misses. */
    public Pick pick(double ox, double oy, double oz, double dx, double dy, double dz) {
        double bestT = Double.NaN;
        for (Piece piece : pieces) {
            double t = piece.box().rayEntry(ox, oy, oz, dx, dy, dz);
            if (!Double.isNaN(t) && (Double.isNaN(bestT) || t < bestT)) {
                bestT = t;
            }
        }
        return Double.isNaN(bestT) ? null : pick(ox + dx * bestT, oy + dy * bestT, oz + dz * bestT);
    }

    /** The typed piece nearest a point, optionally limited to one kind and face; ties go to the lower lane. */
    private Piece nearestPiece(double x, double y, double z, Kind kind, PipeFace face) {
        Piece best = null;
        double bestDistance = Double.MAX_VALUE;
        for (Piece piece : pieces) {
            if (piece.lane() == NO_LANE || (kind != null && piece.kind() != kind) || (face != null && piece.face() != face)) {
                continue;
            }
            double distance = piece.box().distanceTo(x, y, z);
            if (distance < bestDistance - 1.0e-9 || (Math.abs(distance - bestDistance) <= 1.0e-9 && best != null
                    && rank(piece.kind()) < rank(best.kind()))) {
                bestDistance = distance;
                best = piece;
            }
        }
        return best;
    }

    /**
     * The pipe a point belongs to, for wrench and tool targeting: the pipe whose drawn piece the
     * point is on, or else the nearest pipe; ties go to the lower lane.
     *
     * @return the lane, or {@link #NO_LANE} if the bundle is empty
     */
    public int nearestLane(double x, double y, double z) {
        Pick pick = pick(x, y, z);
        if (pick != null) {
            return pick.lane();
        }
        Piece near = nearestPiece(x, y, z, null, null);
        return near == null ? NO_LANE : near.lane();
    }

    /**
     * The spot of pipe {@code index} out of {@code count} sharing a face, as two offsets across the
     * face. One pipe sits in the middle, two side by side, three on a diagonal, and four to nine fill
     * a 3 by 3 grid, edges first.
     */
    static int[] spot(int index, int count) {
        if (count <= 1) {
            return GRID[0];
        }
        if (count == 2) {
            return index == 0 ? GRID[1] : GRID[3];
        }
        if (count == 3) {
            return new int[][] {{-1, -1}, {0, 0}, {1, 1}}[index];
        }
        // Up to eight leave the middle free; a ninth pipe takes it.
        return count < 9 ? GRID[index + 1] : GRID[index];
    }

    /** Places a face offset on the two axes across {@code axis}. */
    private static Cell onAxis(int[] offset, int axis) {
        return switch (axis) {
            case 0 -> new Cell(0, offset[1], offset[0]);
            case 1 -> new Cell(offset[0], 0, offset[1]);
            default -> new Cell(offset[0], offset[1], 0);
        };
    }

    /** 0 for x, 1 for y, 2 for z. */
    public static int axisOf(PipeFace face) {
        return switch (face) {
            case WEST, EAST -> 0;
            case DOWN, UP -> 1;
            case NORTH, SOUTH -> 2;
        };
    }

    /**
     * The axis that pipes with no connections line up along: the axis of the last connected face
     * in face order, so a horizontal run wins over a vertical one, or z for a bundle with nothing
     * connected.
     */
    private static int mainAxis(Source bundle, List<Integer> pipes) {
        int axis = 2;
        for (PipeFace face : PipeFace.values()) {
            for (Integer lane : pipes) {
                if (bundle.connected(lane, face)) {
                    axis = axisOf(face);
                    break;
                }
            }
        }
        return axis;
    }

    /** The axis all of a pipe's arms share, or -1 for a lone core, a corner or a branch. */
    private static int runningAxis(Set<PipeFace> faces) {
        int axis = -1;
        for (PipeFace face : faces) {
            int armAxis = axisOf(face);
            if (axis >= 0 && axis != armAxis) {
                return -1;
            }
            axis = armAxis;
        }
        return axis;
    }

    /** The box that joins the two arms of a straight pipe: as thick as they are and as long as the gap between them. */
    private static PipeBox middle(Cell cell, int axis) {
        double thick = PIPE_SIZE / 2.0;
        double reach = CORE_SIZE / 2.0;
        double x = axis == 0 ? reach : thick;
        double y = axis == 1 ? reach : thick;
        double z = axis == 2 ? reach : thick;
        return new PipeBox(cell.centerX() - x, cell.centerY() - y, cell.centerZ() - z,
                cell.centerX() + x, cell.centerY() + y, cell.centerZ() + z);
    }

    private static PipeBox cube(Cell cell, double size) {
        double half = size / 2.0;
        return new PipeBox(cell.centerX() - half, cell.centerY() - half, cell.centerZ() - half,
                cell.centerX() + half, cell.centerY() + half, cell.centerZ() + half);
    }

    /** The smallest box of whole cells around all the given spots. */
    private static PipeBox cellBounds(List<Cell> cells) {
        PipeBox box = null;
        for (Cell cell : cells) {
            PipeBox cube = cube(cell, CORE_SIZE);
            box = box == null ? cube : new PipeBox(Math.min(box.minX(), cube.minX()), Math.min(box.minY(), cube.minY()),
                    Math.min(box.minZ(), cube.minZ()), Math.max(box.maxX(), cube.maxX()),
                    Math.max(box.maxY(), cube.maxY()), Math.max(box.maxZ(), cube.maxZ()));
        }
        return box;
    }

    private static boolean inside(PipeBox inner, PipeBox outer) {
        return inner.minX() >= outer.minX() && inner.minY() >= outer.minY() && inner.minZ() >= outer.minZ()
                && inner.maxX() <= outer.maxX() && inner.maxY() <= outer.maxY() && inner.maxZ() <= outer.maxZ();
    }

    /** A 2 pixel arm from {@code end} pixels inside the block face to the edge of the middle core slice. */
    private static PipeBox arm(Cell cell, PipeFace face, double end) {
        double half = PIPE_SIZE / 2.0;
        double coreEdge = CORE_SIZE / 2.0;
        double x0 = cell.centerX() - half;
        double x1 = cell.centerX() + half;
        double y0 = cell.centerY() - half;
        double y1 = cell.centerY() + half;
        double z0 = cell.centerZ() - half;
        double z1 = cell.centerZ() + half;
        return switch (face) {
            case DOWN -> new PipeBox(x0, end, z0, x1, 8 - coreEdge, z1);
            case UP -> new PipeBox(x0, 8 + coreEdge, z0, x1, 16 - end, z1);
            case NORTH -> new PipeBox(x0, y0, end, x1, y1, 8 - coreEdge);
            case SOUTH -> new PipeBox(x0, y0, 8 + coreEdge, x1, y1, 16 - end);
            case WEST -> new PipeBox(end, y0, z0, 8 - coreEdge, y1, z1);
            case EAST -> new PipeBox(8 + coreEdge, y0, z0, 16 - end, y1, z1);
        };
    }

    /** A pipe's plug: a core-wide square reaching {@link #PLUG_DEPTH} in from the face. */
    private static PipeBox plug(Cell cell, PipeFace face) {
        double half = PLUG_SIZE / 2.0;
        return slab(face, cell.centerX() - half, cell.centerY() - half, cell.centerZ() - half,
                cell.centerX() + half, cell.centerY() + half, cell.centerZ() + half, 0.0, PLUG_DEPTH);
    }

    /**
     * The part of a plug's box that can be seen: the two plate layers sit over the plug's first pixel against the block face, so
     * its side faces start {@code 2 * PLATE_LAYER} pixels in. An overlay on a plug side is laid over this part only, so none of
     * it hides under the plate.
     *
     * @param plug the plug's box
     * @param face the face the plug sits on
     */
    public static PipeBox visiblePlug(PipeBox plug, PipeFace face) {
        double cut = 2.0 * PLATE_LAYER;
        return switch (face) {
            case DOWN -> new PipeBox(plug.minX(), plug.minY() + cut, plug.minZ(), plug.maxX(), plug.maxY(), plug.maxZ());
            case UP -> new PipeBox(plug.minX(), plug.minY(), plug.minZ(), plug.maxX(), plug.maxY() - cut, plug.maxZ());
            case NORTH -> new PipeBox(plug.minX(), plug.minY(), plug.minZ() + cut, plug.maxX(), plug.maxY(), plug.maxZ());
            case SOUTH -> new PipeBox(plug.minX(), plug.minY(), plug.minZ(), plug.maxX(), plug.maxY(), plug.maxZ() - cut);
            case WEST -> new PipeBox(plug.minX() + cut, plug.minY(), plug.minZ(), plug.maxX(), plug.maxY(), plug.maxZ());
            case EAST -> new PipeBox(plug.minX(), plug.minY(), plug.minZ(), plug.maxX() - cut, plug.maxY(), plug.maxZ());
        };
    }

    /**
     * The box of the arrow overlay on one side face of a plug: the {@link #visiblePlug visible part} of the plug, a hair taller
     * toward {@code side} so the overlay lies just above the plug's own face and the two never fight for the same depth.
     */
    public static PipeBox plugOverlayBox(PipeBox plug, PipeFace plugFace, PipeFace side) {
        PipeBox v = visiblePlug(plug, plugFace);
        double lift = 0.04;
        return switch (side) {
            case DOWN -> new PipeBox(v.minX(), v.minY() - lift, v.minZ(), v.maxX(), v.maxY(), v.maxZ());
            case UP -> new PipeBox(v.minX(), v.minY(), v.minZ(), v.maxX(), v.maxY() + lift, v.maxZ());
            case NORTH -> new PipeBox(v.minX(), v.minY(), v.minZ() - lift, v.maxX(), v.maxY(), v.maxZ());
            case SOUTH -> new PipeBox(v.minX(), v.minY(), v.minZ(), v.maxX(), v.maxY(), v.maxZ() + lift);
            case WEST -> new PipeBox(v.minX() - lift, v.minY(), v.minZ(), v.maxX(), v.maxY(), v.maxZ());
            case EAST -> new PipeBox(v.minX(), v.minY(), v.minZ(), v.maxX() + lift, v.maxY(), v.maxZ());
        };
    }

    /** One layer of the plate: a centered square from {@code from} to one layer deeper. */
    private static PipeBox plate(PipeFace face, double size, double from) {
        double low = 8.0 - size / 2.0;
        double high = 8.0 + size / 2.0;
        return slab(face, low, low, low, high, high, high, from, from + PLATE_LAYER);
    }

    /**
     * A box that spans the given square across the face and reaches from {@code near} to
     * {@code far} pixels in from that face.
     */
    private static PipeBox slab(PipeFace face, double x0, double y0, double z0, double x1, double y1, double z1,
                            double near, double far) {
        return switch (face) {
            case DOWN -> new PipeBox(x0, near, z0, x1, far, z1);
            case UP -> new PipeBox(x0, 16 - far, z0, x1, 16 - near, z1);
            case NORTH -> new PipeBox(x0, y0, near, x1, y1, far);
            case SOUTH -> new PipeBox(x0, y0, 16 - far, x1, y1, 16 - near);
            case WEST -> new PipeBox(near, y0, z0, far, y1, z1);
            case EAST -> new PipeBox(16 - far, y0, z0, 16 - near, y1, z1);
        };
    }
}
