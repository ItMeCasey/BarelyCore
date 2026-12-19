package com.itmecasey.barelycore.internal.material;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;

/**
 * Makes material art look like Minecraft's own: real vanilla textures recolored through a five-step ramp (so the pixel art,
 * outline and shading stay vanilla), plus a few shaped sprites for things vanilla has no picture of.
 */
final class ModJsArtStyle {
    private ModJsArtStyle() {
    }

    /** Reads a vanilla texture such as {@code item/iron_ingot} from the game assets, or null when they are not on the class path. */
    static BufferedImage vanilla(String path) {
        String resource = "assets/minecraft/textures/" + path + ".png";
        for (ClassLoader loader : new ClassLoader[] {Thread.currentThread().getContextClassLoader(), ModJsArtStyle.class.getClassLoader()}) {
            if (loader == null) {
                continue;
            }
            try (InputStream in = loader.getResourceAsStream(resource)) {
                if (in != null) {
                    return javax.imageio.ImageIO.read(in);
                }
            } catch (IOException e) {
                // try the next loader
            }
        }
        return null;
    }

    private static int mix(int rgb, int target, double amount) {
        int r = (int) Math.round(((rgb >> 16) & 0xFF) * (1 - amount) + ((target >> 16) & 0xFF) * amount);
        int g = (int) Math.round(((rgb >> 8) & 0xFF) * (1 - amount) + ((target >> 8) & 0xFF) * amount);
        int b = (int) Math.round((rgb & 0xFF) * (1 - amount) + (target & 0xFF) * amount);
        return (r << 16) | (g << 8) | b;
    }

    /** Outline, shadow, base, light and highlight tones for a material color. */
    static int[] ramp(int rgb) {
        return new int[] {mix(rgb, 0x000000, 0.72), mix(rgb, 0x000000, 0.42), rgb & 0xFFFFFF, mix(rgb, 0xFFFFFF, 0.35), mix(rgb, 0xFFFFFF, 0.70)};
    }

    static double luminance(int argb) {
        return (0.299 * ((argb >> 16) & 0xFF) + 0.587 * ((argb >> 8) & 0xFF) + 0.114 * (argb & 0xFF)) / 255.0;
    }

    private static boolean colorful(int argb) {
        int r = (argb >> 16) & 0xFF;
        int g = (argb >> 8) & 0xFF;
        int b = argb & 0xFF;
        return Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b)) > 14;
    }

    static double shortestHueDelta(double from, double to) {
        double d = (to - from + 0.5) % 1.0;
        if (d < 0) d += 1.0;
        return d - 0.5;
    }

    /**
     * 12-step hue-shifted HSV shading curve (t in [0, 1] from outline/deep shadow to bright highlight).
     * Shadows shift cooler (toward deep indigo) with richer saturation; highlights shift warmer (sunlight)
     * for warm/green hues or crisp icy cyan for blue/violet hues. Neutral gray stays strictly neutral gray.
     */
    static int shadeRich(int rgb, double t) {
        float[] hsb = java.awt.Color.RGBtoHSB((rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF, null);
        double h0 = hsb[0];
        double s0 = hsb[1];
        double v0 = hsb[2];

        double clamped = Math.max(0.0, Math.min(1.0, t));
        double step = Math.round(clamped * 11.0) / 11.0;

        if (s0 < 0.001) {
            double v = Math.max(0.07, Math.min(1.0, v0 * (0.18 + 1.15 * step)));
            return java.awt.Color.HSBtoRGB(0f, 0f, (float) v) & 0xFFFFFF;
        }

        double hDeg = h0 * 360.0;
        double shadowTarget = 245.0 / 360.0;
        double hiTarget;
        if (hDeg >= 175.0 && hDeg <= 300.0) {
            hiTarget = 192.0 / 360.0;
        } else if (hDeg < 35.0 || hDeg > 300.0) {
            hiTarget = 40.0 / 360.0;
        } else {
            hiTarget = 54.0 / 360.0;
        }

        double h, s, v;
        if (step < 0.55) {
            double k = (0.55 - step) / 0.55;
            double dh = shortestHueDelta(h0, shadowTarget) * (0.30 * k);
            h = (h0 + dh) % 1.0;
            if (h < 0) h += 1.0;
            s = s0 > 0.06 ? Math.min(1.0, s0 * (1.0 + 0.28 * k)) : s0;
            v = Math.max(0.07, v0 * (0.18 + 0.82 * (1.0 - k * 0.92)));
        } else {
            double k = (step - 0.55) / 0.45;
            double dh = shortestHueDelta(h0, hiTarget) * (0.28 * k);
            h = (h0 + dh) % 1.0;
            if (h < 0) h += 1.0;
            s = Math.max(0.0, s0 * (1.0 - 0.62 * Math.pow(k, 1.15)));
            v = Math.min(1.0, v0 + (1.0 - v0) * (k * 0.92));
            if (k > 0.72) v = Math.min(1.0, v + 0.08);
        }
        return java.awt.Color.HSBtoRGB((float) h, (float) s, (float) v) & 0xFFFFFF;
    }

    /**
     * Recolors a texture through a 12-step hue-shifted HSV curve. With {@code specksOnly} only colorful
     * pixels change, keeping host rock untouched. {@code dirty} blends the result toward brown.
     */
    static BufferedImage recolor(BufferedImage source, int rgb, boolean specksOnly, boolean dirty) {
        int width = source.getWidth();
        int height = source.getHeight();
        double min = 1;
        double max = 0;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int argb = source.getRGB(x, y);
                if ((argb >>> 24) == 0 || (specksOnly && !colorful(argb))) {
                    continue;
                }
                double l = luminance(argb);
                min = Math.min(min, l);
                max = Math.max(max, l);
            }
        }
        double range = Math.max(0.05, max - min);
        BufferedImage out = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int argb = source.getRGB(x, y);
                int alpha = argb >>> 24;
                if (alpha == 0) {
                    continue;
                }
                if (specksOnly && !colorful(argb)) {
                    out.setRGB(x, y, argb);
                    continue;
                }
                double t = Math.max(0, Math.min(1, (luminance(argb) - min) / range));
                int tone = shadeRich(rgb, t);
                if (dirty) {
                    tone = mix(tone, 0x5E4A38, 0.45);
                }
                out.setRGB(x, y, (alpha << 24) | tone);
            }
        }
        return out;
    }

    /** Splits a sapling texture into leaf and trunk pixels and shades each with its own independent hue-shifted color. */
    static BufferedImage recolorSapling(BufferedImage source, int leafRgb, int logRgb) {
        return recolorSapling(source, "oak", leafRgb, logRgb);
    }

    /** Splits a named vanilla sapling variant ({@code oak}, {@code birch}, {@code spruce}, {@code jungle}, {@code acacia}, {@code cherry}). */
    static BufferedImage recolorSapling(BufferedImage source, String variantName, int leafRgb, int logRgb) {
        int width = source.getWidth();
        int height = source.getHeight();
        double leafMin = 1, leafMax = 0, logMin = 1, logMax = 0;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int argb = source.getRGB(x, y);
                if ((argb >>> 24) == 0) continue;
                double l = luminance(argb);
                if (isLeafPixel(variantName, argb, x, y)) {
                    leafMin = Math.min(leafMin, l);
                    leafMax = Math.max(leafMax, l);
                } else {
                    logMin = Math.min(logMin, l);
                    logMax = Math.max(logMax, l);
                }
            }
        }
        double leafRange = Math.max(0.05, leafMax - leafMin);
        double logRange = Math.max(0.05, logMax - logMin);
        BufferedImage out = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int argb = source.getRGB(x, y);
                int alpha = argb >>> 24;
                if (alpha == 0) continue;
                double l = luminance(argb);
                boolean leaf = isLeafPixel(variantName, argb, x, y);
                double t = leaf ? (l - leafMin) / leafRange : (l - logMin) / logRange;
                int tone = shadeRich(leaf ? leafRgb : logRgb, Math.max(0, Math.min(1, t)));
                out.setRGB(x, y, (alpha << 24) | tone);
            }
        }
        return out;
    }

    private static boolean isLeafPixel(String variantName, int argb, int x, int y) {
        int r = (argb >> 16) & 0xFF;
        int g = (argb >> 8) & 0xFF;
        int b = argb & 0xFF;
        return switch (variantName) {
            case "cherry" -> (r > 150 && b > 120) || (r > g + 25 && b > g - 5 && r > 120);
            case "spruce" -> g >= r - 1 && (b >= r - 8 || g > b + 4);
            case "birch" -> !((r >= 190 && g >= 190) || (y >= 14 && x >= 7 && x <= 9));
            default -> g > r + 2 && g > b + 4;
        };
    }

    private static int hsbColor(double h, double s, double v) {
        double hw = h % 1.0;
        if (hw < 0) hw += 1.0;
        float sc = (float) Math.max(0.0, Math.min(1.0, s));
        float vc = (float) Math.max(0.0, Math.min(1.0, v));
        return java.awt.Color.HSBtoRGB((float) hw, sc, vc) & 0xFFFFFF;
    }

    /** Derives a lighter, slightly warmer, softer heartwood color from a bark color. */
    static int deriveHeartwood(int barkRgb) {
        float[] hsb = java.awt.Color.RGBtoHSB((barkRgb >> 16) & 0xFF, (barkRgb >> 8) & 0xFF, barkRgb & 0xFF, null);
        double h0 = hsb[0], s0 = hsb[1], v0 = hsb[2];
        double v = Math.min(0.88, v0 * 1.32 + 0.10);
        if (s0 < 0.001) return hsbColor(0.0, 0.0, v);
        double h = h0 + shortestHueDelta(h0, 38.0 / 360.0) * 0.25;
        double s = s0 * 0.78;
        return hsbColor(h, s, v);
    }

    private static int shadeBarkPixel(int barkRgb, double lum, double t, String variantName) {
        float[] hsb = java.awt.Color.RGBtoHSB((barkRgb >> 16) & 0xFF, (barkRgb >> 8) & 0xFF, barkRgb & 0xFF, null);
        double h0 = hsb[0], s0 = hsb[1], v0 = hsb[2];
        boolean gray = s0 < 0.001;
        if ("birch".equals(variantName)) {
            if (lum < 0.55) {
                double kt = Math.max(0.0, Math.min(1.0, (lum - 0.18) / 0.37));
                double v = 0.15 + 0.19 * kt;
                if (gray) return hsbColor(0.0, 0.0, v);
                double h = h0 + shortestHueDelta(h0, 28.0 / 360.0) * 0.45;
                double s = Math.min(0.28, s0 * 0.22 + 0.04);
                return hsbColor(h, s, v);
            }
            double bt = Math.max(0.0, Math.min(1.0, (lum - 0.55) / 0.45));
            double v = Math.min(0.92, v0 * (0.78 + 0.27 * bt));
            if (gray) return hsbColor(0.0, 0.0, v);
            double h = h0 + shortestHueDelta(h0, 44.0 / 360.0) * (0.10 * bt);
            double s = Math.max(0.0, s0 * (1.0 - 0.12 * bt));
            return hsbColor(h, s, v);
        }
        if (t < 0.28) {
            double k = t / 0.28;
            double v = Math.min(0.92, v0 * (0.34 + 0.30 * k));
            if (gray) return hsbColor(0.0, 0.0, v);
            double h = h0 + shortestHueDelta(h0, 240.0 / 360.0) * (0.18 * (1.0 - k));
            double s = s0 * 0.52;
            return hsbColor(h, s, v);
        }
        double k = (t - 0.28) / 0.72;
        double v = Math.min(0.92, v0 * (0.64 + 0.48 * k));
        if (gray) return hsbColor(0.0, 0.0, v);
        double h = h0 + shortestHueDelta(h0, 44.0 / 360.0) * (0.10 * k);
        double s = Math.max(0.0, s0 * (1.0 - 0.14 * k));
        return hsbColor(h, s, v);
    }

    private static int shadeHeartwoodPixel(int heartRgb, double t) {
        float[] hsb = java.awt.Color.RGBtoHSB((heartRgb >> 16) & 0xFF, (heartRgb >> 8) & 0xFF, heartRgb & 0xFF, null);
        double h0 = hsb[0], s0 = hsb[1], v0 = hsb[2];
        double v = Math.max(0.10, Math.min(0.94, v0 * (0.62 + 0.48 * t)));
        if (s0 < 0.001) return hsbColor(0.0, 0.0, v);
        double h, s;
        if (t < 0.45) {
            double k = (0.45 - t) / 0.45;
            h = h0 + shortestHueDelta(h0, 240.0 / 360.0) * (0.10 * k);
            s = s0 * (1.0 - 0.18 * k);
        } else {
            double k = (t - 0.45) / 0.55;
            h = h0 + shortestHueDelta(h0, 42.0 / 360.0) * (0.10 * k);
            s = s0 * (1.0 - 0.10 * k);
        }
        return hsbColor(h, s, v);
    }

    /** Recolors a log side texture with desaturated bark fissures (and neutral charcoal knots on {@code birch}). */
    static BufferedImage recolorWoodLog(BufferedImage source, int barkRgb, String variantName) {
        int width = source.getWidth();
        int height = source.getHeight();
        double min = 1, max = 0;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int argb = source.getRGB(x, y);
                if ((argb >>> 24) == 0) continue;
                double l = luminance(argb);
                min = Math.min(min, l);
                max = Math.max(max, l);
            }
        }
        double range = Math.max(0.05, max - min);
        BufferedImage out = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int argb = source.getRGB(x, y);
                int alpha = argb >>> 24;
                if (alpha == 0) continue;
                double lum = luminance(argb);
                double t = Math.max(0, Math.min(1, (lum - min) / range));
                out.setRGB(x, y, (alpha << 24) | shadeBarkPixel(barkRgb, lum, t, variantName));
            }
        }
        return out;
    }

    /** Recolors a log end-grain texture: outer 1px bark rim + inner growth rings in {@code heartwoodRgb}. */
    static BufferedImage recolorWoodLogTop(BufferedImage source, int barkRgb, int heartwoodRgb, String variantName) {
        int width = source.getWidth();
        int height = source.getHeight();
        double oMin = 1, oMax = 0, iMin = 1, iMax = 0;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int argb = source.getRGB(x, y);
                if ((argb >>> 24) == 0) continue;
                double l = luminance(argb);
                if (x == 0 || x == width - 1 || y == 0 || y == height - 1) {
                    oMin = Math.min(oMin, l);
                    oMax = Math.max(oMax, l);
                } else {
                    iMin = Math.min(iMin, l);
                    iMax = Math.max(iMax, l);
                }
            }
        }
        double oRange = Math.max(0.05, oMax - oMin);
        double iRange = Math.max(0.05, iMax - iMin);
        BufferedImage out = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int argb = source.getRGB(x, y);
                int alpha = argb >>> 24;
                if (alpha == 0) continue;
                double lum = luminance(argb);
                int tone;
                if (x == 0 || x == width - 1 || y == 0 || y == height - 1) {
                    double t = Math.max(0, Math.min(1, (lum - oMin) / oRange));
                    tone = shadeBarkPixel(barkRgb, lum, t, variantName);
                } else {
                    double t = Math.max(0, Math.min(1, (lum - iMin) / iRange));
                    tone = shadeHeartwoodPixel(heartwoodRgb, t);
                }
                out.setRGB(x, y, (alpha << 24) | tone);
            }
        }
        return out;
    }

    /** Recolors a stripped log side or end-grain texture with crisp matte wood fibers. */
    static BufferedImage recolorWoodStripped(BufferedImage source, int heartwoodRgb, boolean isTop) {
        int width = source.getWidth();
        int height = source.getHeight();
        double min = 1, max = 0;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int argb = source.getRGB(x, y);
                if ((argb >>> 24) == 0) continue;
                double l = luminance(argb);
                min = Math.min(min, l);
                max = Math.max(max, l);
            }
        }
        double range = Math.max(0.05, max - min);
        float[] hsb = java.awt.Color.RGBtoHSB((heartwoodRgb >> 16) & 0xFF, (heartwoodRgb >> 8) & 0xFF, heartwoodRgb & 0xFF, null);
        double h0 = hsb[0], s0 = hsb[1], v0 = hsb[2];
        boolean gray = s0 < 0.001;
        BufferedImage out = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int argb = source.getRGB(x, y);
                int alpha = argb >>> 24;
                if (alpha == 0) continue;
                double t = Math.max(0, Math.min(1, (luminance(argb) - min) / range));
                double v = Math.max(0.12, Math.min(0.94, v0 * (0.68 + 0.46 * t)));
                if (isTop && (x == 0 || x == width - 1 || y == 0 || y == height - 1)) {
                    v *= 0.85;
                }
                int tone;
                if (gray) {
                    tone = hsbColor(0.0, 0.0, v);
                } else if (t < 0.5) {
                    double k = (0.5 - t) / 0.5;
                    tone = hsbColor(h0 + shortestHueDelta(h0, 240.0 / 360.0) * (0.08 * k), Math.min(1.0, s0 * (1.0 + 0.12 * k)), v);
                } else {
                    double k = (t - 0.5) / 0.5;
                    tone = hsbColor(h0 + shortestHueDelta(h0, 42.0 / 360.0) * (0.10 * k), Math.max(0.0, s0 * (1.0 - 0.12 * k)), v);
                }
                out.setRGB(x, y, (alpha << 24) | tone);
            }
        }
        return out;
    }

    /** Recolors planks with desaturated board seams and subtle per-board tone variation across the 4 horizontal strips. */
    static BufferedImage recolorWoodPlanks(BufferedImage source, int heartwoodRgb) {
        int width = source.getWidth();
        int height = source.getHeight();
        double min = 1, max = 0;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int argb = source.getRGB(x, y);
                if ((argb >>> 24) == 0) continue;
                double l = luminance(argb);
                min = Math.min(min, l);
                max = Math.max(max, l);
            }
        }
        double range = Math.max(0.05, max - min);
        float[] hsb = java.awt.Color.RGBtoHSB((heartwoodRgb >> 16) & 0xFF, (heartwoodRgb >> 8) & 0xFF, heartwoodRgb & 0xFF, null);
        double h0 = hsb[0], s0 = hsb[1], v0 = hsb[2];
        boolean gray = s0 < 0.001;
        double[] boardV = {1.02, 0.96, 1.00, 0.94};
        double[] boardH = {-4.0, 3.0, -1.0, 4.0};
        BufferedImage out = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < height; y++) {
            int bi = Math.min(3, y / 4);
            for (int x = 0; x < width; x++) {
                int argb = source.getRGB(x, y);
                int alpha = argb >>> 24;
                if (alpha == 0) continue;
                double t = Math.max(0, Math.min(1, (luminance(argb) - min) / range));
                int tone;
                if (t < 0.18) {
                    double k = t / 0.18;
                    double v = Math.max(0.09, Math.min(0.94, v0 * (0.42 + 0.24 * k)));
                    tone = gray ? hsbColor(0.0, 0.0, v)
                            : hsbColor(h0 + shortestHueDelta(h0, 240.0 / 360.0) * (0.14 * (1.0 - k)), s0 * 0.68, v);
                } else {
                    double k = (t - 0.18) / 0.82;
                    double v = Math.max(0.10, Math.min(0.94, v0 * (0.72 + 0.44 * k) * boardV[bi]));
                    tone = gray ? hsbColor(0.0, 0.0, v)
                            : hsbColor(h0 + boardH[bi] / 360.0 + shortestHueDelta(h0, 42.0 / 360.0) * (0.08 * k),
                                    Math.max(0.0, s0 * (1.0 - 0.10 * k)), v);
                }
                out.setRGB(x, y, (alpha << 24) | tone);
            }
        }
        return out;
    }

    static int lerpRgb(int c1, int c2, double t) {
        double ct = Math.max(0.0, Math.min(1.0, t));
        int r = (int) Math.round(((c1 >> 16) & 0xFF) + (((c2 >> 16) & 0xFF) - ((c1 >> 16) & 0xFF)) * ct);
        int g = (int) Math.round(((c1 >> 8) & 0xFF) + (((c2 >> 8) & 0xFF) - ((c1 >> 8) & 0xFF)) * ct);
        int b = (int) Math.round((c1 & 0xFF) + ((c2 & 0xFF) - (c1 & 0xFF)) * ct);
        return (r << 16) | (g << 8) | b;
    }

    /** Exact diagonal boundary for acorn cap + stem (upper-right) vs smooth nut body (lower-left) in {@code seed_2.png}. */
    private static boolean isAcornCap(int x, int y) {
        if (y < 2 || y > 22) return false;
        int startX = switch (y) {
            case 2, 3, 4, 5, 6, 7 -> 0;
            case 8 -> 8;
            case 9 -> 12;
            case 10 -> 13;
            case 11 -> 15;
            case 12 -> 16;
            case 13 -> 18;
            case 14 -> 19;
            case 15, 16 -> 20;
            case 17 -> 21;
            case 18, 19 -> 22;
            default -> 23;
        };
        return x >= startX;
    }

    /**
     * Recolors the 4 bundled 32x32 seed variants in two-tone botanical style:
     * {@code 0} grain (hull + kernel), {@code 1} pod (ribbed husk + glowing ridge),
     * {@code 2} acorn (cap+stem + nut body), {@code 3} sprout (leaves+stem + seed kernel).
     */
    static BufferedImage recolorSeed(BufferedImage source, int variant, int primaryRgb, int secondaryRgb) {
        int width = source.getWidth();
        int height = source.getHeight();
        BufferedImage out = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        if (variant == 2 || variant == 3) {
            double secMin = 1, secMax = 0, priMin = 1, priMax = 0;
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    int argb = source.getRGB(x, y);
                    if ((argb >>> 24) == 0) continue;
                    double l = luminance(argb);
                    boolean secondary = variant == 2 ? isAcornCap(x, y) : y <= 12;
                    if (secondary) {
                        secMin = Math.min(secMin, l);
                        secMax = Math.max(secMax, l);
                    } else {
                        priMin = Math.min(priMin, l);
                        priMax = Math.max(priMax, l);
                    }
                }
            }
            double secRange = Math.max(0.05, secMax - secMin);
            double priRange = Math.max(0.05, priMax - priMin);
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    int argb = source.getRGB(x, y);
                    int alpha = argb >>> 24;
                    if (alpha == 0) continue;
                    double l = luminance(argb);
                    boolean secondary = variant == 2 ? isAcornCap(x, y) : y <= 12;
                    double t = secondary ? (l - secMin) / secRange : (l - priMin) / priRange;
                    int tone = shadeRich(secondary ? secondaryRgb : primaryRgb, Math.max(0, Math.min(1, t)));
                    out.setRGB(x, y, (alpha << 24) | tone);
                }
            }
            return out;
        }
        double min = 1, max = 0;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int argb = source.getRGB(x, y);
                if ((argb >>> 24) == 0) continue;
                double l = luminance(argb);
                min = Math.min(min, l);
                max = Math.max(max, l);
            }
        }
        double range = Math.max(0.05, max - min);
        double midLo = variant == 0 ? 0.28 : 0.34;
        double midHi = variant == 0 ? 0.62 : 0.68;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int argb = source.getRGB(x, y);
                int alpha = argb >>> 24;
                if (alpha == 0) continue;
                double t = Math.max(0, Math.min(1, (luminance(argb) - min) / range));
                int huskCol = shadeRich(secondaryRgb, Math.min(1.0, t * 1.15));
                int coreCol = shadeRich(primaryRgb, t);
                int tone = t <= midLo ? huskCol : (t >= midHi ? coreCol : lerpRgb(huskCol, coreCol, (t - midLo) / (midHi - midLo)));
                out.setRGB(x, y, (alpha << 24) | tone);
            }
        }
        return out;
    }

    /** Keeps {@code host} untouched and overlays only the colorful recolored ore specks from {@code speckSource}. */
    static BufferedImage compositeOre(BufferedImage host, BufferedImage speckSource, int rgb) {
        BufferedImage recoloredSpecks = recolor(speckSource, rgb, true, false);
        int width = host.getWidth();
        int height = host.getHeight();
        BufferedImage out = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                out.setRGB(x, y, host.getRGB(x, y));
            }
        }
        int cw = Math.min(width, speckSource.getWidth());
        int ch = Math.min(height, speckSource.getHeight());
        for (int y = 0; y < ch; y++) {
            for (int x = 0; x < cw; x++) {
                int argb = speckSource.getRGB(x, y);
                if ((argb >>> 24) > 0 && colorful(argb)) {
                    out.setRGB(x, y, recoloredSpecks.getRGB(x, y));
                }
            }
        }
        return out;
    }

    /** A flat sprite from a shape: dark outline, light on the top-left edge, shadow on the bottom-right edge. */
    static BufferedImage shaped(boolean[][] mask, int rgb) {
        int[] ramp = ramp(rgb);
        int size = mask.length;
        boolean[][] outline = new boolean[size][size];
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                outline[y][x] = mask[y][x] && (y == 0 || x == 0 || y == size - 1 || x == size - 1
                    || !mask[y - 1][x] || !mask[y + 1][x] || !mask[y][x - 1] || !mask[y][x + 1]);
            }
        }
        BufferedImage out = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                if (!mask[y][x]) {
                    continue;
                }
                int tone;
                if (outline[y][x]) {
                    tone = ramp[0];
                } else if (outline[y - 1][x] || outline[y][x - 1]) {
                    tone = ramp[4];
                } else if (outline[y + 1][x] || outline[y][x + 1]) {
                    tone = ramp[1];
                } else {
                    tone = ((x + y) % 4 == 0) ? ramp[3] : ramp[2];
                }
                out.setRGB(x, y, 0xFF000000 | tone);
            }
        }
        return out;
    }

    /** A filled circle; edge pixels get the outline. */
    static boolean[][] disc(double radius) {
        boolean[][] mask = new boolean[16][16];
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                mask[y][x] = Math.hypot(x - 7.5, y - 7.5) <= radius;
            }
        }
        return mask;
    }

    /** An eight-tooth cog with a round hole. */
    static boolean[][] gear() {
        boolean[][] mask = new boolean[16][16];
        double teeth = 8;
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                double dx = x - 7.5;
                double dy = y - 7.5;
                double d = Math.hypot(dx, dy);
                double phase = (Math.atan2(dy, dx) / (2 * Math.PI) * teeth) % 1.0;
                if (phase < 0) {
                    phase += 1;
                }
                boolean tooth = d <= 7.6 && Math.abs(phase - 0.5) <= 0.3;
                mask[y][x] = d >= 2.0 && (d <= 5.8 || tooth);
            }
        }
        return mask;
    }
}
