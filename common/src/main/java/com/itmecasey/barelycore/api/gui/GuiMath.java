package com.itmecasey.barelycore.api.gui;

/** Pixel arithmetic shared by the widgets. */
public final class GuiMath {
    /** The middle pixel of a glyph's picture, counted from its texture's corner. */
    public static final int GLYPH_MIDDLE = 7;

    private GuiMath() {
    }

    /** The middle pixel of a box; odd box sizes center a glyph exactly. */
    public static int middle(int start, int size) {
        return start + size / 2;
    }

    /** A value as part of a whole, clamped to 0..1; 0 when the whole is not positive. */
    public static double fraction(long value, long whole) {
        if (whole <= 0 || value <= 0) {
            return 0.0;
        }
        return Math.min(1.0, (double) value / whole);
    }

    /** Filled pixels of a bar; at least one pixel when there is anything at all. */
    public static int filled(long value, long whole, int length) {
        double fraction = fraction(value, whole);
        return fraction <= 0 ? 0 : Math.max(1, (int) Math.round(fraction * length));
    }

    /**
     * Half the height of a progress arrow at a column: a shaft a third of the height for the first two thirds of the
     * width, then a head that narrows to a point.
     */
    public static int arrowHalfHeight(int column, int width, int height) {
        int shaftEnd = width * 2 / 3;
        if (column < shaftEnd) {
            return Math.max(1, height / 6);
        }
        int headLength = width - shaftEnd;
        return Math.max(1, (width - column) * (height / 2) / Math.max(1, headLength));
    }

    /** A color with each channel multiplied by {@code factor}, clamped to 255; alpha is kept. */
    public static int shade(int argb, double factor) {
        int red = Math.min(255, (int) (((argb >> 16) & 0xFF) * factor));
        int green = Math.min(255, (int) (((argb >> 8) & 0xFF) * factor));
        int blue = Math.min(255, (int) ((argb & 0xFF) * factor));
        return (argb & 0xFF000000) | red << 16 | green << 8 | blue;
    }
}
