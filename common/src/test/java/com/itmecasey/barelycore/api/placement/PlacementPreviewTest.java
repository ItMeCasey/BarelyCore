package com.itmecasey.barelycore.api.placement;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PlacementPreviewTest {
    @Test
    void rotatesQuarterTurnsAndHorizontalIndicesProperly() {
        assertEquals(0, PlacementRotationState.normalize(4));
        assertEquals(3, PlacementRotationState.normalize(-1));
        assertEquals(1, PlacementRotationState.clockwise(0));
        assertEquals(3, PlacementRotationState.counterClockwise(0));
        assertEquals(2, PlacementRotationState.step(0, 2));
        assertEquals(3, PlacementRotationState.step(0, 3));

        // 0=SOUTH -> CW -> 1=WEST -> CW -> 2=NORTH -> CW -> 3=EAST
        assertEquals(1, PlacementRotationState.rotateHorizontalIndex(0, 1));
        assertEquals(2, PlacementRotationState.rotateHorizontalIndex(0, 2));
        assertEquals(3, PlacementRotationState.rotateHorizontalIndex(0, 3));
        assertEquals(0, PlacementRotationState.rotateHorizontalIndex(0, 4));
    }

    @Test
    void tracksPerPlayerServerRotationAndGlobalModeOverride() {
        UUID player = UUID.randomUUID();
        try {
            assertEquals(0, PlacementRotationState.getServerRotation(player));
            PlacementRotationState.setServerRotation(player, 5);
            assertEquals(1, PlacementRotationState.getServerRotation(player));
            PlacementRotationState.clearServerRotation(player);
            assertEquals(0, PlacementRotationState.getServerRotation(player));

            PlacementRotationState.setClientRotation(0);
            assertEquals(1, PlacementRotationState.stepClient(1));
            assertEquals(0, PlacementRotationState.stepClient(3));

            PlacementRotationState.setGlobalModeOverride(null);
            assertEquals(PlacementPreviewMode.TRANSLUCENT_GHOST,
                    PlacementRotationState.effectiveMode(PlacementPreviewMode.TRANSLUCENT_GHOST));
            assertEquals(PlacementPreviewMode.OUTLINE,
                    PlacementRotationState.effectiveMode(PlacementPreviewMode.OUTLINE));

            PlacementRotationState.setGlobalModeOverride(PlacementPreviewMode.OUTLINE);
            assertEquals(PlacementPreviewMode.OUTLINE,
                    PlacementRotationState.effectiveMode(PlacementPreviewMode.TRANSLUCENT_GHOST));
        } finally {
            PlacementRotationState.clearServerRotation(player);
            PlacementRotationState.setClientRotation(0);
            PlacementRotationState.setGlobalModeOverride(null);
        }
    }

    @Test
    void stylePresetsAndValidationWork() {
        PlacementPreviewStyle ghost = PlacementPreviewStyle.ghost();
        assertEquals(PlacementPreviewMode.TRANSLUCENT_GHOST, ghost.mode());
        PlacementPreviewStyle outline = PlacementPreviewStyle.outline().withLineWidth(3.0f);
        assertEquals(PlacementPreviewMode.OUTLINE, outline.mode());
        assertEquals(3.0f, outline.lineWidth());
        assertTrue(ghost.showArrow());
        assertFalse(ghost.withoutArrow().showArrow());
        assertTrue(outline.withShowArrow(false).showArrow() == false);
        assertThrows(IllegalArgumentException.class, () -> ghost.withLineWidth(0.0f));
    }

    @Test
    void connectedSilhouetteRemovesInternalSeamsAndMergesCollinearEdges() {
        // Two side-by-side half boxes forming one unit cube must produce exactly 12 clean outer edges (no center seam).
        List<ModelOutlineEdges.Edge> merged = ModelOutlineEdges.silhouette(List.of(
                new ModelOutlineEdges.Box(0.0, 0.0, 0.0, 0.5, 1.0, 1.0),
                new ModelOutlineEdges.Box(0.5, 0.0, 0.0, 1.0, 1.0, 1.0)
        ));
        assertEquals(12, merged.size(), () -> "Expected 12 outer edges, got: " + merged);

        // Two stacked boxes forming a stair L-shape must have no internal flat seam on the shared back/side faces.
        List<ModelOutlineEdges.Edge> stair = ModelOutlineEdges.silhouette(List.of(
                new ModelOutlineEdges.Box(0.0, 0.0, 0.0, 1.0, 0.5, 1.0),
                new ModelOutlineEdges.Box(0.0, 0.5, 0.5, 1.0, 1.0, 1.0)
        ));
        // An L-prism extruded along X has 6 vertices on each end face (12 end edges) + 6 connecting X edges = 18 edges.
        assertEquals(18, stair.size(), () -> "Expected 18 silhouette edges for stair, got: " + stair);
    }
}
