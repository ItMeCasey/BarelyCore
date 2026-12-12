package com.itmecasey.barelycore.api.gui;

/** Pixel arithmetic shared by the widgets. */
public final class GuiMath {
    private GuiMath() {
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

    /** A color part of the way from {@code from} to {@code to}; {@code amount} is 0 to 1. */
    public static int mix(int from, int to, double amount) {
        int result = 0;
        for (int shift = 0; shift <= 24; shift += 8) {
            int a = from >>> shift & 0xFF;
            int b = to >>> shift & 0xFF;
            result |= (int) Math.round(a + (b - a) * amount) << shift;
        }
        return result;
    }

    /** A color with each channel multiplied by {@code factor}, clamped to 255; alpha is kept. */
    public static int shade(int argb, double factor) {
        int red = Math.min(255, (int) (((argb >> 16) & 0xFF) * factor));
        int green = Math.min(255, (int) (((argb >> 8) & 0xFF) * factor));
        int blue = Math.min(255, (int) ((argb & 0xFF) * factor));
        return (argb & 0xFF000000) | red << 16 | green << 8 | blue;
    }

    /** Height of a scroll thumb on a track, for {@code view} units shown out of {@code content}. */
    public static int thumbSize(int track, int view, int content) {
        return Math.min(track, Math.max(8, track * view / Math.max(view, content)));
    }

    /** A count in at most four characters, such as 950, 1.2k, 34k or 5.6M. */
    public static String compact(long count) {
        if (count < 1000) {
            return Long.toString(count);
        }
        String units = "kMBTqQ";
        long value = count;
        int unit = -1;
        while (value >= 1000) {
            long tenths = value / 100;
            value /= 1000;
            unit++;
            if (value < 10 && tenths % 10 != 0) {
                return value + "." + tenths % 10 + units.charAt(unit);
            }
        }
        return Long.toString(value) + units.charAt(unit);
    }
}
