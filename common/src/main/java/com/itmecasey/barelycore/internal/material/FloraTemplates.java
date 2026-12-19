package com.itmecasey.barelycore.internal.material;

import com.itmecasey.barelycore.api.material.MaterialEffect;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Objects;
import javax.imageio.ImageIO;

/**
 * Generates default 32x32 two-tone and three-tone flora textures (crops, plants, flowers) from the bundled
 * neutral grayscale templates under {@code /assets/barelycore/textures/flora/}.
 */
public final class FloraTemplates {
    private FloraTemplates() { }

    private static BufferedImage load(String name) {
        String path = "/assets/barelycore/textures/flora/" + name + ".png";
        try (InputStream stream = FloraTemplates.class.getResourceAsStream(path)) {
            BufferedImage image = stream == null ? null : ImageIO.read(stream);
            if (image == null) throw new IllegalStateException("Missing or unreadable flora template " + path);
            return image;
        } catch (IOException exception) {
            throw new IllegalStateException("Could not read flora template " + path, exception);
        }
    }

    /** Renders a crop growth stage ({@code 0..3}) for {@code grain}, {@code bush}, {@code root}, or {@code vine}. */
    public static BufferedImage cropStage(String family, int stage, int foliageRgb, int cropRgb) {
        int clamped = Math.max(0, Math.min(3, stage));
        BufferedImage source = load("crop_" + family + "_" + clamped);
        if (clamped <= 1) {
            return recolorSplit(source, foliageRgb, foliageRgb, (x, y, l) -> false, false);
        }
        return recolorSplit(source, foliageRgb, cropRgb, (x, y, l) -> switch (family) {
            case "grain" -> (clamped == 3 && y <= 14 && l >= 0.30) || (clamped == 2 && y <= 16 && l >= 0.45);
            case "bush" -> l >= (clamped == 3 ? 0.58 : 0.62);
            case "root" -> (clamped == 3 && y >= 21 && l >= 0.32) || (clamped == 2 && y >= 26 && l >= 0.48);
            default -> l >= (clamped == 3 ? 0.58 : 0.62); // vine
        }, false);
    }

    /** Renders a plant variant ({@code tuft}, {@code fern}, {@code mushroom}, or {@code reed}). */
    public static BufferedImage plant(String style, int primaryRgb, int secondaryRgb) {
        BufferedImage source = load("plant_" + style);
        if ("mushroom".equals(style)) {
            return recolorSplit(source, primaryRgb, secondaryRgb,
                    (x, y, l) -> (y <= 13 && x <= 19) || (x >= 17 && y <= 22), false);
        }
        if ("reed".equals(style)) {
            return recolorSplit(source, primaryRgb, secondaryRgb,
                    (x, y, l) -> (y <= 15 && x <= 12) || (y >= 5 && y <= 12 && x >= 13 && x <= 19) || (y <= 15 && x >= 20),
                    false);
        }
        // tuft & fern: lush base fading gently into sunlit tip secondaryRgb
        int width = source.getWidth();
        int height = source.getHeight();
        double min = 1, max = 0;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int argb = source.getRGB(x, y);
                if ((argb >>> 24) == 0) continue;
                double l = ModJsArtStyle.luminance(argb);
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
                double t = Math.max(0, Math.min(1, (ModJsArtStyle.luminance(argb) - min) / range));
                int c1 = ModJsArtStyle.shadeRich(primaryRgb, t);
                int c2 = ModJsArtStyle.shadeRich(secondaryRgb, t);
                double blend = Math.max(0.0, Math.min(1.0, (t - 0.45) / 0.50)) * 0.85;
                out.setRGB(x, y, (alpha << 24) | ModJsArtStyle.lerpRgb(c1, c2, blend));
            }
        }
        return out;
    }

    /** Renders a 3-color flower ({@code blossom}, {@code tulip}, {@code star}, or {@code cluster}). */
    public static BufferedImage flower(String style, int stemRgb, int petalRgb, int accentRgb) {
        BufferedImage source = load("flower_" + style);
        int width = source.getWidth();
        int height = source.getHeight();
        double[] min = {1, 1, 1};
        double[] max = {0, 0, 0};
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int argb = source.getRGB(x, y);
                if ((argb >>> 24) == 0) continue;
                int reg = flowerRegion(style, x, y);
                double l = ModJsArtStyle.luminance(argb);
                min[reg] = Math.min(min[reg], l);
                max[reg] = Math.max(max[reg], l);
            }
        }
        int[] colors = {stemRgb, petalRgb, accentRgb};
        BufferedImage out = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int argb = source.getRGB(x, y);
                int alpha = argb >>> 24;
                if (alpha == 0) continue;
                int reg = flowerRegion(style, x, y);
                double range = Math.max(0.05, max[reg] - min[reg]);
                double t = Math.max(0, Math.min(1, (ModJsArtStyle.luminance(argb) - min[reg]) / range));
                if (reg == 2) t = 0.25 + 0.75 * t; // keep small accent pips bright & crisp
                out.setRGB(x, y, (alpha << 24) | ModJsArtStyle.shadeRich(colors[reg], t));
            }
        }
        return out;
    }

    /** Derives a bright contrasting center accent color from a flower's petal color. */
    public static int deriveFlowerAccent(int petalRgb) {
        float[] hsb = Color.RGBtoHSB((petalRgb >> 16) & 0xFF, (petalRgb >> 8) & 0xFF, petalRgb & 0xFF, null);
        double hDeg = hsb[0] * 360.0;
        // Yellow/gold petals get a warm amber-orange center; everything else gets sunlit golden pollen
        double targetHue = (hDeg >= 38.0 && hDeg <= 72.0) ? 18.0 / 360.0 : 48.0 / 360.0;
        double sat = (hDeg >= 38.0 && hDeg <= 72.0) ? 0.85 : 0.72;
        double val = (hDeg >= 38.0 && hDeg <= 72.0) ? 0.92 : 0.98;
        return Color.HSBtoRGB((float) targetHue, (float) sat, (float) val) & 0xFFFFFF;
    }

    /** Encodes a flora sprite (applying {@link MaterialEffect} animation when requested) as PNG bytes. */
    public static byte[] encode(BufferedImage image, int effectRgb, MaterialEffect effect) {
        Objects.requireNonNull(image, "image");
        Objects.requireNonNull(effect, "effect");
        BufferedImage finalImage = effect.isAnimated() ? MaterialEffects.animate(image, effectRgb, effect) : image;
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            ImageIO.write(finalImage, "png", output);
            return output.toByteArray();
        } catch (IOException exception) {
            throw new IllegalStateException("Could not encode flora sprite", exception);
        }
    }

    /** Returns {@code 0} for stem, {@code 1} for petal, {@code 2} for petal accent. */
    private static int flowerRegion(String style, int x, int y) {
        return switch (style) {
            case "blossom" -> {
                if (y >= 19) yield 0;
                yield Math.hypot(x - 15.5, y - 10.5) <= 2.45 ? 2 : 1;
            }
            case "tulip" -> {
                if (y >= 14) yield 0;
                boolean inner = (y <= 5 && x >= 14 && x <= 17) || (y == 6 && x >= 15 && x <= 16);
                yield inner ? 2 : 1;
            }
            case "star" -> {
                if (y >= 22) yield 0;
                yield Math.hypot(x - 15.5, y - 11.2) <= 2.35 ? 2 : 1;
            }
            default -> { // cluster
                if (y >= 16) yield 0;
                boolean pip = Math.hypot(x - 16.0, y - 5.0) <= 1.05
                        || Math.hypot(x - 8.5, y - 10.0) <= 1.05
                        || Math.hypot(x - 15.2, y - 11.0) <= 1.25
                        || Math.hypot(x - 22.2, y - 11.2) <= 1.05;
                yield pip ? 2 : 1;
            }
        };
    }

    @FunctionalInterface
    private interface MaskPredicate {
        boolean test(int x, int y, double lum);
    }

    private static BufferedImage recolorSplit(BufferedImage source, int primary, int secondary,
            MaskPredicate isSecondary, boolean brightenSecondary) {
        int width = source.getWidth();
        int height = source.getHeight();
        double pMin = 1, pMax = 0, sMin = 1, sMax = 0;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int argb = source.getRGB(x, y);
                if ((argb >>> 24) == 0) continue;
                double l = ModJsArtStyle.luminance(argb);
                if (isSecondary.test(x, y, l)) {
                    sMin = Math.min(sMin, l);
                    sMax = Math.max(sMax, l);
                } else {
                    pMin = Math.min(pMin, l);
                    pMax = Math.max(pMax, l);
                }
            }
        }
        double pRange = Math.max(0.05, pMax - pMin);
        double sRange = Math.max(0.05, sMax - sMin);
        BufferedImage out = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int argb = source.getRGB(x, y);
                int alpha = argb >>> 24;
                if (alpha == 0) continue;
                double l = ModJsArtStyle.luminance(argb);
                boolean sec = isSecondary.test(x, y, l);
                double t = sec ? (l - sMin) / sRange : (l - pMin) / pRange;
                if (sec && brightenSecondary) t = 0.25 + 0.75 * t;
                int tone = ModJsArtStyle.shadeRich(sec ? secondary : primary, Math.max(0, Math.min(1, t)));
                out.setRGB(x, y, (alpha << 24) | tone);
            }
        }
        return out;
    }
}
