package com.itmecasey.barelycore.internal.appearance;

import java.util.Arrays;
import java.util.Locale;
import java.util.Properties;

/** How the player wants Core's GUIs to look, apart from the color mode, and the pixels of a panel that looks so. */
public record Appearance(boolean vanilla, int accent, int opacity, boolean noise, int range, int density, int grain,
                         int gradient, int direction, boolean restyleVanilla, boolean motion) {
    /** Backwards-compatible 9-arg constructor (defaults {@code restyleVanilla} to {@code false}). */
    public Appearance(boolean vanilla, int accent, int opacity, boolean noise, int range, int density, int grain,
                      int gradient, int direction) {
        this(vanilla, accent, opacity, noise, range, density, grain, gradient, direction, false, true);
    }
    /** An accent of {@code -1} is the color mode's own. */
    public static final int THEME_ACCENT = -1;
    public static final Appearance DEFAULT = new Appearance(false, THEME_ACCENT, 100, false, 14, 100, 1, 0, 0, false, true);

    /** How much lighter and darker the two ends of a full gradient are, together. */
    private static final int GRADIENT_SPAN = 120;

    public Appearance {
        accent = accent < 0 ? THEME_ACCENT : accent & 0xFFFFFF;
        opacity = clamp(opacity, 30, 100);
        range = clamp(range, 1, 64);
        density = clamp(density, 0, 100);
        grain = clamp(grain, 1, 6);
        gradient = clamp(gradient, 0, 100);
        direction = clamp(direction, 0, 359);
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    public Appearance withVanilla(boolean value) {
        return new Appearance(value, accent, opacity, noise, range, density, grain, gradient, direction, restyleVanilla, motion);
    }

    public Appearance withAccent(int value) {
        return new Appearance(vanilla, value, opacity, noise, range, density, grain, gradient, direction, restyleVanilla, motion);
    }

    public Appearance withOpacity(int value) {
        return new Appearance(vanilla, accent, value, noise, range, density, grain, gradient, direction, restyleVanilla, motion);
    }

    public Appearance withNoise(boolean value) {
        return new Appearance(vanilla, accent, opacity, value, range, density, grain, gradient, direction, restyleVanilla, motion);
    }

    public Appearance withRange(int value) {
        return new Appearance(vanilla, accent, opacity, noise, value, density, grain, gradient, direction, restyleVanilla, motion);
    }

    public Appearance withDensity(int value) {
        return new Appearance(vanilla, accent, opacity, noise, range, value, grain, gradient, direction, restyleVanilla, motion);
    }

    public Appearance withGrain(int value) {
        return new Appearance(vanilla, accent, opacity, noise, range, density, value, gradient, direction, restyleVanilla, motion);
    }

    public Appearance withGradient(int value) {
        return new Appearance(vanilla, accent, opacity, noise, range, density, grain, value, direction, restyleVanilla, motion);
    }

    public Appearance withDirection(int value) {
        return new Appearance(vanilla, accent, opacity, noise, range, density, grain, gradient, value, restyleVanilla, motion);
    }

    public Appearance withRestyleVanilla(boolean value) {
        return new Appearance(vanilla, accent, opacity, noise, range, density, grain, gradient, direction, value, motion);
    }

    public Appearance withMotion(boolean value) {
        return new Appearance(vanilla, accent, opacity, noise, range, density, grain, gradient, direction, restyleVanilla,
                value);
    }

    /** Whether a panel is more than one color, so it is drawn from a generated texture. */
    public boolean patterned() {
        return noise && density > 0 || gradient > 0;
    }

    /** A color with the panel opacity applied. */
    public int faded(int argb) {
        return (argb >>> 24) * opacity / 100 << 24 | argb & 0xFFFFFF;
    }

    /** The ARGB pixels of a panel, row by row. The same size and settings always give the same pixels. */
    public int[] pixels(int argb, int width, int height) {
        int[] out = new int[width * height];
        Arrays.fill(out, argb);
        shade(out, width, height);
        return out;
    }

    /** Puts the opacity, noise and gradient on a finished picture. */
    public void shade(int[] out, int width, int height) {
        double radians = Math.toRadians(direction);
        double dx = Math.cos(radians);
        double dy = Math.sin(radians);
        double reach = Math.abs(dx) * Math.max(1, width - 1) + Math.abs(dy) * Math.max(1, height - 1);
        double strength = gradient / 100.0 * GRADIENT_SPAN / reach;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                double delta = ((x - (width - 1) / 2.0) * dx + (y - (height - 1) / 2.0) * dy) * strength;
                if (noise) {
                    int hash = hash(x / grain, y / grain);
                    if ((hash >>> 16) % 100 < density) {
                        delta += (hash & 0xFFFF) % (2 * range + 1) - range;
                    }
                }
                out[y * width + x] = shift(faded(out[y * width + x]), (int) Math.round(delta));
            }
        }
    }

    private static int hash(int x, int y) {
        int h = x * 0x9E3779B1 ^ y * 0x85EBCA77;
        h ^= h >>> 15;
        h *= 0x2C1B3C6D;
        h ^= h >>> 12;
        h *= 0x297A2D39;
        return h ^ h >>> 15;
    }

    private static int shift(int argb, int delta) {
        return argb & 0xFF000000 | clamp((argb >> 16 & 0xFF) + delta, 0, 255) << 16
                | clamp((argb >> 8 & 0xFF) + delta, 0, 255) << 8 | clamp((argb & 0xFF) + delta, 0, 255);
    }

    public Properties write() {
        Properties out = new Properties();
        out.setProperty("style", vanilla ? "vanilla" : "barely");
        out.setProperty("accent", accent < 0 ? "theme" : String.format(Locale.ROOT, "#%06X", accent));
        out.setProperty("opacity", Integer.toString(opacity));
        out.setProperty("noise", Boolean.toString(noise));
        out.setProperty("noiseRange", Integer.toString(range));
        out.setProperty("noiseDensity", Integer.toString(density));
        out.setProperty("noiseGrain", Integer.toString(grain));
        out.setProperty("gradient", Integer.toString(gradient));
        out.setProperty("gradientDirection", Integer.toString(direction));
        out.setProperty("restyleVanilla", Boolean.toString(restyleVanilla));
        out.setProperty("motion", Boolean.toString(motion));
        return out;
    }

    /** Settings from a saved file; anything missing or unreadable is the default. */
    public static Appearance read(Properties in) {
        Appearance d = DEFAULT;
        int accent = THEME_ACCENT;
        String color = in.getProperty("accent", "");
        if (color.matches("#[0-9a-fA-F]{6}")) {
            accent = Integer.parseInt(color.substring(1), 16);
        }
        return new Appearance("vanilla".equals(in.getProperty("style")), accent, number(in, "opacity", d.opacity),
                Boolean.parseBoolean(in.getProperty("noise")), number(in, "noiseRange", d.range),
                number(in, "noiseDensity", d.density), number(in, "noiseGrain", d.grain),
                number(in, "gradient", d.gradient), number(in, "gradientDirection", d.direction),
                Boolean.parseBoolean(in.getProperty("restyleVanilla")),
                !"false".equals(in.getProperty("motion")));
    }

    private static int number(Properties in, String key, int fallback) {
        try {
            return Integer.parseInt(in.getProperty(key, "").trim());
        } catch (NumberFormatException missing) {
            return fallback;
        }
    }
}
