package com.itmecasey.barelycore.api.placement;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Shared quarter-turn rotation state ({@code 0..3} clockwise steps) used by both the client placement preview
 * and the server-synced rotation offset so dedicated servers place the exact same facing the player sees.
 */
public final class PlacementRotationState {
    private static final Map<UUID, Integer> SERVER_ROTATIONS = new ConcurrentHashMap<>();
    private static volatile int clientRotation;
    private static volatile PlacementPreviewMode globalModeOverride;

    private PlacementRotationState() {}

    /** Normalizes any integer quarter-turn delta into {@code [0, 3]}. */
    public static int normalize(int turns) {
        return Math.floorMod(turns, 4);
    }

    /** Steps {@code turns} by {@code delta} quarter-turns clockwise (negative or {@code 3} = counter-clockwise). */
    public static int step(int turns, int delta) {
        return Math.floorMod(turns + delta, 4);
    }

    /** Advances {@code turns} one quarter-turn clockwise. */
    public static int clockwise(int turns) {
        return (turns + 1) & 3;
    }

    /** Advances {@code turns} one quarter-turn counter-clockwise. */
    public static int counterClockwise(int turns) {
        return (turns + 3) & 3;
    }

    /**
     * Rotates a horizontal direction 2D index (Minecraft's {@code Direction.get2DDataValue()} order:
     * {@code 0=SOUTH, 1=WEST, 2=NORTH, 3=EAST}) clockwise by {@code turns} quarter-turns.
     */
    public static int rotateHorizontalIndex(int dir2d, int turns) {
        return Math.floorMod(dir2d + normalize(turns), 4);
    }

    /** Current client-side rotation offset ({@code 0..3}). */
    public static int clientRotation() {
        return clientRotation;
    }

    /** Sets the client-side rotation offset ({@code 0..3}). */
    public static void setClientRotation(int turns) {
        clientRotation = normalize(turns);
    }

    /** Steps the client-side rotation offset by {@code delta} and returns the new value ({@code 0..3}). */
    public static int stepClient(int delta) {
        int next = step(clientRotation, delta);
        clientRotation = next;
        return next;
    }

    /** Records a player's synced rotation offset on the server. */
    public static void setServerRotation(UUID playerId, int turns) {
        if (playerId != null) {
            SERVER_ROTATIONS.put(playerId, normalize(turns));
        }
    }

    /** Returns a player's synced rotation offset on the server ({@code 0..3}, defaults to {@code 0}). */
    public static int getServerRotation(UUID playerId) {
        return playerId == null ? 0 : SERVER_ROTATIONS.getOrDefault(playerId, 0);
    }

    /** Removes a player's stored rotation offset (e.g. on disconnect). */
    public static void clearServerRotation(UUID playerId) {
        if (playerId != null) {
            SERVER_ROTATIONS.remove(playerId);
        }
    }

    /** Optional player-level override for preview render mode ({@code null} respects each mod's default). */
    public static PlacementPreviewMode globalModeOverride() {
        return globalModeOverride;
    }

    /** Sets an optional player-level override for preview render mode ({@code null} clears override). */
    public static void setGlobalModeOverride(PlacementPreviewMode mode) {
        globalModeOverride = mode;
    }

    /** Resolves the effective mode, preferring the player's override when set. */
    public static PlacementPreviewMode effectiveMode(PlacementPreviewMode modDefault) {
        PlacementPreviewMode override = globalModeOverride;
        return override != null ? override : (modDefault != null ? modDefault : PlacementPreviewMode.TRANSLUCENT_GHOST);
    }
}
