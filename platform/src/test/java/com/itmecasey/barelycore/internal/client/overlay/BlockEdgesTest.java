package com.itmecasey.barelycore.internal.client.overlay;

import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BlockEdgesTest {
    @Test
    void outlineOneBlock() {
        assertEquals(12, BlockEdges.silhouette(List.of(new int[] {0, 0, 0})).size());
    }

    @Test
    void adjacentBlocksMergeWithoutInternalEdges() {
        var edges = BlockEdges.silhouette(List.of(new int[] {0, 0, 0}, new int[] {1, 0, 0}));
        assertEquals(12, edges.size());
        assertTrue(edges.stream().noneMatch(edge -> edge.x0() == 1 && edge.x1() == 1));
    }

    @Test
    void concaveShapeKeepsItsInnerCrease() {
        var edges = BlockEdges.silhouette(List.of(new int[] {0, 0, 0}, new int[] {1, 0, 0}, new int[] {0, 0, 1}));
        assertEquals(18, edges.size());
        assertTrue(edges.contains(new BlockEdges.Edge(1, 0, 1, 1, 1, 1)));
    }

    @Test
    void disconnectedGroupsKeepSeparateSilhouettes() {
        assertEquals(24, BlockEdges.silhouette(List.of(new int[] {0, 0, 0}, new int[] {3, 0, 0})).size());
    }
}
