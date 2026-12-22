package com.itmecasey.barelycore.internal;

/** What the moving parts of a theme follow: the clock, and what the widgets on the screen last showed. */
public final class ThemeMotion {
    private static final long RINGS = 700;

    private static long opened;
    private static long finished = Long.MIN_VALUE / 2;
    private static double energy = -1;
    private static double progress = -1;
    private static int endX;
    private static int endY;

    private ThemeMotion() {
    }

    static long now() {
        return System.nanoTime() / 1_000_000;
    }

    /** A screen has opened. */
    static void open() {
        opened = now();
        finished = Long.MIN_VALUE / 2;
        energy = -1;
        progress = -1;
    }

    /** Milliseconds since the screen opened. */
    static long sinceOpen() {
        return now() - opened;
    }

    public static void energy(double fraction) {
        energy = fraction;
    }

    /** A progress arrow shows {@code fraction} and ends at this point; {@code done} the moment it starts over. */
    public static void progress(double fraction, int x, int y, boolean done) {
        progress = fraction;
        endX = x;
        endY = y;
        if (done) {
            finished = now();
        }
    }

    /** 0 to 1, or half when the screen shows no energy. */
    static double energy() {
        return energy < 0 ? 0.5 : energy;
    }

    static double progress() {
        return Math.max(0, progress);
    }

    static int endX() {
        return endX;
    }

    static int endY() {
        return endY;
    }

    /** How far the rings of the last finish have come, or -1. */
    static double rings() {
        long since = now() - finished;
        return since >= 0 && since < RINGS ? since / (double) RINGS : -1;
    }

    /** 1 at noon, 0 at midnight. */
    static double daylight() {
        return (Math.sin(Canvases.dayTime() / 24000.0 * 2 * Math.PI) + 1) / 2;
    }
}
