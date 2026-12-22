package com.itmecasey.barelycore.internal.theme;

import java.util.List;

/**
 * Something on a panel: a fixed picture, or one that moves. {@code at} is empty for an effect that covers the panel.
 *
 * @param source what a glow follows
 * @param period milliseconds of one round
 */
public record ThemeEffect(Type type, ThemePart part, Anchor at, int x, int y, int minWidth, int minHeight, Source source,
                          int period, float min, float max, float speedX, float speedY, float parallax, int frames,
                          int count, int size, List<Integer> colors) {
    public enum Type {
        /** A picture in a fixed place. */
        DECAL,
        /** A picture whose strength follows something. */
        GLOW,
        /** A repeating picture that slides, by itself or against the pointer. */
        DRIFT,
        /** A picture of {@code frames} frames, one under the other. */
        FRAMES,
        /** Small squares falling through the panel. */
        FALL,
        /** Sparks around the end of a running progress arrow. */
        SPARKS,
        /** Rings from the end of a progress arrow that has just finished. */
        RINGS
    }

    public enum Source { TIME, ENERGY, PROGRESS, DAYLIGHT, AGE }

    public enum Anchor {
        TOP_LEFT(0, 0), TOP(1, 0), TOP_RIGHT(2, 0), LEFT(0, 1), CENTER(1, 1), RIGHT(2, 1), BOTTOM_LEFT(0, 2),
        BOTTOM(1, 2), BOTTOM_RIGHT(2, 2);

        private final int column;
        private final int row;

        Anchor(int column, int row) {
            this.column = column;
            this.row = row;
        }

        /** The left edge of something {@code size} wide in {@code room}. */
        public int left(int room, int size) {
            return (room - size) * column / 2;
        }

        public int top(int room, int size) {
            return (room - size) * row / 2;
        }
    }

    public boolean fits(int width, int height) {
        return width >= minWidth && height >= minHeight;
    }
}
