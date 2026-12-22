package com.itmecasey.barelycore.internal.theme;

import java.util.Arrays;

/**
 * Repaints vanilla's gray GUI textures in a theme. It knows vanilla's palette: panel, slot, their light and dark edges.
 * A texture a resource pack has drawn in other colors is left alone.
 */
public final class VanillaArt {
    private static final int BLACK = 0xFF000000;
    private static final int PANEL = 0xFFC6C6C6;
    private static final int SLOT = 0xFF8B8B8B;
    private static final int SLOT_DARK = 0xFF373737;
    private static final int LIGHT = 0xFFFFFFFF;
    private static final int SHADE = 0xFF555555;
    /** Width of the outline and bevel around a panel. */
    private static final int FRAME = 3;
    private static final int CELL = 18;
    /** The narrowest sunken box, a scroll bar's track. */
    private static final int SMALLEST = 12;

    /** The theme's pieces, in any size. */
    public interface Look {
        ThemeImage panel(int width, int height);

        ThemeImage slot();

        /** A sunken box larger than a slot. */
        ThemeImage field(int width, int height);

        int panelColor();

        int slotColor();

        int edgeColor();

        /** Arrows and other marks drawn on the panel. */
        int markColor();
    }

    private VanillaArt() {
    }

    /** A container background with its panel, slots and arrows repainted, or null when it is not in vanilla's look. */
    public static ThemeImage container(ThemeImage in, Look look) {
        int origin = is(in, 20, 0, BLACK) ? 0 : is(in, 21, 1, BLACK) ? 1 : -1;
        if (origin < 0) {
            return null;
        }
        int width = 0;
        for (int x = origin + 60; x < in.width() && width == 0; x++) {
            if (is(in, x, origin + 4, BLACK) && is(in, x - 1, origin + 4, SHADE)) {
                width = x - origin + 1;
            }
        }
        int height = 0;
        for (int y = origin + 60; y < in.height() && height == 0; y++) {
            if (is(in, origin + 4, y, BLACK) && is(in, origin + 4, y - 1, SHADE)) {
                height = y - origin + 1;
            }
        }
        if (width == 0 || height == 0) {
            return null;
        }
        ThemeImage out = new ThemeImage(in.width(), in.height(), in.pixels().clone());
        ThemeImage panel = look.panel(width, height);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int at = (origin + y) * in.width() + origin + x;
                boolean frame = x < FRAME || y < FRAME || x >= width - FRAME || y >= height - FRAME;
                int old = in.pixels()[at];
                if (frame || old == PANEL || old >>> 24 == 0) {
                    out.pixels()[at] = BLACK | panel.at(x, y);
                } else {
                    out.pixels()[at] = old == SLOT ? BLACK | look.markColor() : shade(old, look);
                }
            }
        }
        slots(in, out, panel, origin, look);
        return out;
    }

    /**
     * Clears the panel color baked in behind arrows, flames and crosses, so the theme's panel shows instead. Only
     * pixels at or right of {@code left} or at or under {@code top}, and above {@code bottom}, are looked at.
     */
    public static ThemeImage overlays(ThemeImage in, int left, int top, int bottom) {
        ThemeImage out = new ThemeImage(in.width(), in.height(), in.pixels().clone());
        for (int y = 0; y < Math.min(bottom, in.height()); y++) {
            for (int x = 0; x < in.width(); x++) {
                if ((x >= left || y >= top) && is(in, x, y, PANEL)) {
                    out.pixels()[y * in.width() + x] = 0;
                }
            }
        }
        return out;
    }

    /** A small gray picture such as a creative tab, color by color. */
    public static ThemeImage recolor(ThemeImage in, Look look) {
        ThemeImage out = new ThemeImage(in.width(), in.height(), in.pixels().clone());
        for (int i = 0; i < out.pixels().length; i++) {
            out.pixels()[i] = in.pixels()[i] == PANEL ? BLACK | look.panelColor() : shade(in.pixels()[i], look);
        }
        return out;
    }

    private static int shade(int argb, Look look) {
        return switch (argb) {
            case SLOT -> BLACK | look.slotColor();
            case SLOT_DARK, LIGHT, SHADE -> BLACK | look.edgeColor();
            default -> argb;
        };
    }

    /** Finds every sunken box by its dark top and left edge and puts the theme's in its place. */
    private static void slots(ThemeImage in, ThemeImage out, ThemeImage panel, int origin, Look look) {
        boolean[] done = new boolean[in.pixels().length];
        ThemeImage slot = look.slot();
        for (int y = 0; y < in.height() - 1; y++) {
            for (int x = 0; x < in.width() - 1; x++) {
                if (done[y * in.width() + x] || !is(in, x, y, SLOT_DARK) || !is(in, x + 1, y + 1, SLOT)) {
                    continue;
                }
                int width = 1;
                while (is(in, x + width, y, SLOT_DARK)) {
                    width++;
                }
                int height = 1;
                while (is(in, x, y + height, SLOT_DARK)) {
                    height++;
                }
                width++;
                height++;
                if (width < SMALLEST || height < SMALLEST || !is(in, x + width - 1, y + height - 1, LIGHT)) {
                    continue;
                }
                ThemeImage box = width == CELL && height == CELL ? slot : look.field(width, height);
                for (int row = 0; row < height; row++) {
                    for (int column = 0; column < width; column++) {
                        int at = (y + row) * in.width() + x + column;
                        int old = in.pixels()[at];
                        done[at] = true;
                        if (old == SLOT || old == SLOT_DARK || old == LIGHT) {
                            // What shows through the slot is the panel under it.
                            int left = x + column - origin;
                            int top = y + row - origin;
                            boolean inside = left >= 0 && top >= 0 && left < panel.width() && top < panel.height();
                            int under = BLACK | (inside ? panel.at(left, top) : look.panelColor());
                            out.pixels()[at] = ThemeImage.over(box.at(column, row), under);
                        }
                    }
                }
            }
        }
    }

    private static boolean is(ThemeImage in, int x, int y, int argb) {
        return x >= 0 && y >= 0 && x < in.width() && y < in.height() && in.at(x, y) == argb;
    }

    /** Darkens a button until vanilla's white text can be read on it. */
    public static ThemeImage forWhiteText(ThemeImage in, double brightest) {
        long sum = 0;
        for (int argb : in.pixels()) {
            sum += (argb >> 16 & 0xFF) * 3L + (argb >> 8 & 0xFF) * 6L + (argb & 0xFF);
        }
        double mean = sum / 10.0 / in.pixels().length / 255;
        if (mean <= brightest) {
            return in;
        }
        double keep = brightest / mean;
        int[] out = Arrays.stream(in.pixels()).map(argb -> argb & BLACK | (int) ((argb >> 16 & 0xFF) * keep) << 16
                | (int) ((argb >> 8 & 0xFF) * keep) << 8 | (int) ((argb & 0xFF) * keep)).toArray();
        return new ThemeImage(in.width(), in.height(), out);
    }
}
