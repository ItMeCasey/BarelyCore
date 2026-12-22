package com.itmecasey.barelycore.api.pipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.itmecasey.barelycore.api.pipe.PipeLayout.Kind;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class PipeLayoutTest {
    /** {@code pipes} pipes that all connect to the same faces; the faces in {@code parts} hold a side part. */
    private static PipeLayout layout(int pipes, Set<PipeFace> connected, Set<PipeFace> machines, Set<PipeFace> parts) {
        return PipeLayout.of(new PipeLayout.Source() {
            @Override
            public List<Integer> lanes() {
                return IntStream.range(0, pipes).boxed().toList();
            }

            @Override
            public boolean connected(int lane, PipeFace face) {
                return connected.contains(face) && (!parts.contains(face) || lane == 0);
            }

            @Override
            public boolean machine(int lane, PipeFace face) {
                return machines.contains(face);
            }

            @Override
            public boolean part(PipeFace face) {
                return parts.contains(face);
            }
        });
    }

    private static PipeLayout pipe(PipeFace... faces) {
        Set<PipeFace> set = EnumSet.noneOf(PipeFace.class);
        set.addAll(List.of(faces));
        return layout(1, set, Set.of(), Set.of());
    }

    private static long count(PipeLayout layout, Kind kind) {
        return layout.pieces().stream().filter(piece -> piece.kind() == kind).count();
    }

    @Test
    void onlyAStraightPipeHasNoNode() {
        for (int mask = 0; mask < 64; mask++) {
            Set<PipeFace> faces = EnumSet.noneOf(PipeFace.class);
            for (PipeFace face : PipeFace.values()) {
                if ((mask >> face.index() & 1) != 0) {
                    faces.add(face);
                }
            }
            PipeLayout layout = layout(1, faces, Set.of(), Set.of());
            boolean straight = faces.size() == 2 && faces.contains(faces.iterator().next().opposite());
            assertEquals(straight ? 0 : 1, count(layout, Kind.CORE), faces.toString());
            assertEquals(straight ? 1 : 0, count(layout, Kind.MIDDLE), faces.toString());
            assertEquals(faces.size(), count(layout, Kind.ARM), faces.toString());
        }
    }

    @Test
    void aStraightPipeHasOneThicknessFromEndToEnd() {
        PipeLayout layout = pipe(PipeFace.WEST, PipeFace.EAST);
        double length = 0;
        for (PipeLayout.Piece piece : layout.pieces()) {
            assertEquals(PipeLayout.PIPE_SIZE, piece.box().maxY() - piece.box().minY());
            assertEquals(PipeLayout.PIPE_SIZE, piece.box().maxZ() - piece.box().minZ());
            length += piece.box().maxX() - piece.box().minX();
        }
        assertEquals(16.0, length);
    }

    @Test
    void aStraightPipeInABundleHasNoNodeEither() {
        PipeLayout layout = layout(3, Set.of(PipeFace.NORTH, PipeFace.SOUTH), Set.of(), Set.of());
        assertEquals(0, count(layout, Kind.CORE));
        assertEquals(3, count(layout, Kind.MIDDLE));
    }

    @Test
    void aSidePartTakesThePlaceOfThePlateAndPlug() {
        Set<PipeFace> both = Set.of(PipeFace.DOWN, PipeFace.UP);
        PipeLayout layout = layout(2, both, both, Set.of(PipeFace.DOWN));
        assertTrue(layout.pieces().stream().noneMatch(p -> p.face() == PipeFace.DOWN && p.kind() != Kind.ARM));
        PipeBox arm = layout.armOf(0, PipeFace.DOWN);
        assertEquals(PipeLayout.PART_DEPTH, arm.minY());
        assertEquals(8.0, (arm.minX() + arm.maxX()) / 2);
        assertEquals(8.0, (arm.minZ() + arm.maxZ()) / 2);
        assertNull(layout.armOf(1, PipeFace.DOWN));
        assertEquals(2, layout.pieces().stream().filter(p -> p.face() == PipeFace.UP && p.kind() == Kind.PLUG).count());
    }

    @Test
    void turnedBoxesTouchTheirSide() {
        PipeBox low = new PipeBox(1, 0, 3, 12, 2, 14);
        for (PipeFace side : PipeFace.values()) {
            PipeBox box = low.turnedTo(side);
            assertTrue(box.hasVolume());
            double gap = switch (side) {
                case DOWN -> box.minY();
                case UP -> 16 - box.maxY();
                case NORTH -> box.minZ();
                case SOUTH -> 16 - box.maxZ();
                case WEST -> box.minX();
                case EAST -> 16 - box.maxX();
            };
            assertEquals(0.0, gap, side.toString());
        }
    }
}
