package com.itmecasey.barelycore.internal.material;

import com.itmecasey.barelycore.api.material.MaterialEffect;
import java.awt.image.BufferedImage;

/**
 * Builds vertical sprite-strip animations (Minecraft native {@code .png} + {@code .png.mcmeta} format) for any base
 * material sprite size (16x16, 32x32, etc.).
 */
public final class MaterialEffects {
    private MaterialEffects() {}

    /** Returns a vertically stacked frame strip for {@code effect}, or {@code base} unchanged for {@link MaterialEffect#NONE}. */
    public static BufferedImage animate(BufferedImage base, int rgb, MaterialEffect effect) {
        if (effect == null || !effect.isAnimated()) return base;
        int w = base.getWidth();
        int h = base.getHeight();
        int count = effect.frames();
        BufferedImage strip = new BufferedImage(w, h * count, BufferedImage.TYPE_INT_ARGB);
        for (int f = 0; f < count; f++) {
            BufferedImage frame = copy(base);
            switch (effect) {
                case SPARKLE -> applySparkle(frame, rgb, f, count);
                case SPARKS -> applySparks(frame, rgb, f, count);
                case SHIMMER -> applyShimmer(frame, rgb, f, count);
                case PULSE -> applyPulse(frame, rgb, f, count);
                case EMBERS -> applyEmbers(frame, rgb, f, count);
                case NONE -> {}
            }
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    strip.setRGB(x, f * h + y, frame.getRGB(x, y));
                }
            }
        }
        return strip;
    }

    private static BufferedImage copy(BufferedImage src) {
        BufferedImage out = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < src.getHeight(); y++) {
            for (int x = 0; x < src.getWidth(); x++) {
                out.setRGB(x, y, src.getRGB(x, y));
            }
        }
        return out;
    }

    private static int mixRgb(int rgb, int target, double amount) {
        int r = (int) Math.round(((rgb >> 16) & 0xFF) * (1 - amount) + ((target >> 16) & 0xFF) * amount);
        int g = (int) Math.round(((rgb >> 8) & 0xFF) * (1 - amount) + ((target >> 8) & 0xFF) * amount);
        int b = (int) Math.round((rgb & 0xFF) * (1 - amount) + (target & 0xFF) * amount);
        return (clamp(r) << 16) | (clamp(g) << 8) | clamp(b);
    }

    private static int clamp(int v) {
        return Math.max(0, Math.min(255, v));
    }

    private static void blend(BufferedImage img, int x, int y, int rgb, double alpha) {
        if (x < 0 || y < 0 || x >= img.getWidth() || y >= img.getHeight()) return;
        double a = Math.max(0.0, Math.min(1.0, alpha));
        int dst = img.getRGB(x, y);
        int da = (dst >>> 24) & 0xFF;
        int r = (int) Math.round(((dst >> 16) & 0xFF) * (1 - a) + ((rgb >> 16) & 0xFF) * a);
        int g = (int) Math.round(((dst >> 8) & 0xFF) * (1 - a) + ((rgb >> 8) & 0xFF) * a);
        int b = (int) Math.round((dst & 0xFF) * (1 - a) + (rgb & 0xFF) * a);
        int outA = Math.max(da, (int) Math.round(255 * a));
        img.setRGB(x, y, (clamp(outA) << 24) | (clamp(r) << 16) | (clamp(g) << 8) | clamp(b));
    }

    private static int sx(BufferedImage img, double norm) {
        return (int) Math.round(norm * (img.getWidth() - 1));
    }

    private static int sy(BufferedImage img, double norm) {
        return (int) Math.round(norm * (img.getHeight() - 1));
    }

    private static int unit(BufferedImage img) {
        return Math.max(1, img.getWidth() / 16);
    }

    private static void drawTwinkle(BufferedImage img, int x, int y, int radius, int tint, double alpha) {
        int u = unit(img);
        blend(img, x, y, 0xFFFFFF, alpha);
        if (u > 1) {
            blend(img, x + 1, y, 0xFFFFFF, alpha * 0.7);
            blend(img, x, y + 1, 0xFFFFFF, alpha * 0.7);
        }
        int arm = radius * u;
        for (int i = 1; i <= arm; i++) {
            double falloff = alpha * (1.0 - (double) i / (arm + 1.0)) * 0.85;
            blend(img, x - i, y, tint, falloff);
            blend(img, x + i, y, tint, falloff);
            blend(img, x, y - i, tint, falloff);
            blend(img, x, y + i, tint, falloff);
        }
    }

    private static void applySparkle(BufferedImage img, int rgb, int f, int count) {
        int tint = mixRgb(rgb, 0xFFFFFF, 0.75);
        double[][] stars = {
                {0.46, 0.16, 0},
                {0.82, 0.34, 2},
                {0.20, 0.42, 4},
                {0.58, 0.56, 6},
                {0.34, 0.74, 1},
        };
        for (double[] s : stars) {
            int peak = (int) s[2];
            int dist = Math.min((f - peak + count) % count, (peak - f + count) % count);
            if (dist == 0) drawTwinkle(img, sx(img, s[0]), sy(img, s[1]), 2, tint, 1.0);
            else if (dist == 1) drawTwinkle(img, sx(img, s[0]), sy(img, s[1]), 1, tint, 0.85);
            else if (dist == 2) drawTwinkle(img, sx(img, s[0]), sy(img, s[1]), 0, tint, 0.55);
        }
    }

    private static void applySparks(BufferedImage img, int rgb, int f, int count) {
        int arcColor = mixRgb(rgb, 0xFFFFFF, 0.65);
        int u = unit(img);
        double[][][] arcs = {
                {{0.14, 0.28}, {0.20, 0.20}, {0.28, 0.20}, {0.28, 0.14}},
                {{0.72, 0.14}, {0.78, 0.20}, {0.78, 0.28}, {0.86, 0.34}},
                {{0.08, 0.54}, {0.14, 0.48}, {0.20, 0.54}, {0.14, 0.60}},
                {{0.80, 0.60}, {0.86, 0.66}, {0.80, 0.74}, {0.72, 0.80}},
                {{0.26, 0.80}, {0.34, 0.86}, {0.42, 0.86}},
                {{0.60, 0.08}, {0.66, 0.14}, {0.60, 0.22}},
                {{0.20, 0.68}, {0.28, 0.74}, {0.20, 0.80}},
                {{0.86, 0.40}, {0.92, 0.46}, {0.86, 0.54}},
        };
        for (int arcIdx : new int[] {f % arcs.length, (f + 3) % arcs.length}) {
            double[][] pts = arcs[arcIdx];
            for (int i = 0; i < pts.length; i++) {
                int ax = sx(img, pts[i][0]);
                int ay = sy(img, pts[i][1]);
                int c = (i == 0 || i == pts.length - 1) ? 0xFFFFFF : arcColor;
                for (int dy = 0; dy < u; dy++) {
                    for (int dx = 0; dx < u; dx++) {
                        blend(img, ax + dx, ay + dy, c, 0.95);
                    }
                }
            }
        }
        double[][] motes = {{0.08, 0.14}, {0.90, 0.20}, {0.06, 0.66}, {0.92, 0.72}, {0.40, 0.04}, {0.66, 0.92}, {0.14, 0.88}, {0.86, 0.08}};
        double[] m = motes[(f * 3) % motes.length];
        int mx = sx(img, m[0]);
        int my = sy(img, m[1]);
        for (int dy = 0; dy < u; dy++) {
            for (int dx = 0; dx < u; dx++) {
                blend(img, mx + dx, my + dy, 0xFFFFFF, 0.9);
            }
        }
    }

    private static void applyShimmer(BufferedImage img, int rgb, int f, int count) {
        int tint = mixRgb(rgb, 0xFFFFFF, 0.80);
        int span = img.getWidth() + img.getHeight();
        double band = -0.06 * span + ((double) f / count) * (span * 1.12);
        double narrow = Math.max(1.2, img.getWidth() * 0.08);
        double wide = Math.max(2.8, img.getWidth() * 0.18);
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                if (((img.getRGB(x, y) >>> 24) & 0xFF) == 0) continue;
                double d = Math.abs((x + y) - band);
                if (d < narrow) blend(img, x, y, 0xFFFFFF, 0.65);
                else if (d < wide) blend(img, x, y, tint, 0.35);
            }
        }
    }

    private static void applyPulse(BufferedImage img, int rgb, int f, int count) {
        int tint = mixRgb(rgb, 0xFFFFFF, 0.72);
        double wave = 0.5 + 0.5 * Math.sin(2.0 * Math.PI * f / count);
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                int argb = img.getRGB(x, y);
                if (((argb >>> 24) & 0xFF) == 0) continue;
                int r = (argb >> 16) & 0xFF;
                int g = (argb >> 8) & 0xFF;
                int b = argb & 0xFF;
                double lum = (0.299 * r + 0.587 * g + 0.114 * b) / 255.0;
                blend(img, x, y, tint, wave * (0.08 + 0.42 * lum));
            }
        }
    }

    private static void applyEmbers(BufferedImage img, int rgb, int f, int count) {
        int hot = mixRgb(rgb, 0xFFF2AA, 0.75);
        int warm = mixRgb(rgb, 0xFF5511, 0.45);
        int u = unit(img);
        double[][] motes = {
                {0.20, 0.90, 1, 0},
                {0.46, 0.94, -1, 2},
                {0.72, 0.84, 1, 4},
                {0.90, 0.94, -1, 6},
                {0.34, 0.78, 0, 5},
                {0.60, 0.90, 1, 1},
        };
        int h = img.getHeight();
        for (double[] m : motes) {
            int step = (f + (int) m[3]) % count;
            if (step >= 6) continue;
            int my = ((sy(img, m[1]) - step * (h / 8)) % h + h) % h;
            int sway = (int) m[2];
            int xOff = (sway > 0 && step >= 2 && step <= 4) ? u : ((sway < 0 && step >= 2 && step <= 4) ? -u : 0);
            int mx = Math.max(0, Math.min(img.getWidth() - u, sx(img, m[0]) + xOff));
            int c = step <= 1 ? 0xFFFFF0 : (step <= 3 ? hot : warm);
            double a = step <= 1 ? 0.95 : (step <= 3 ? 0.85 : 0.55);
            for (int dy = 0; dy < u; dy++) {
                for (int dx = 0; dx < u; dx++) {
                    blend(img, mx + dx, my + dy, c, a);
                }
            }
        }
    }
}
