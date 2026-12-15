package com.itmecasey.barelycore.internal.material;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/** Material templates copied from ModJS UnifyMaterials and ArtStyle. */
public final class ModJsMaterialTemplates {
    private ModJsMaterialTemplates() {}


    /** Recolors a vanilla texture such as {@code item/iron_ingot}; the game's assets must be on the class path. */
    public static BufferedImage recolored(String vanillaPath, int rgb, boolean specksOnly, boolean dirty) {
        BufferedImage source = ModJsArtStyle.vanilla(vanillaPath);
        if (source == null) {
            throw new IllegalStateException("Missing Minecraft texture assets/minecraft/textures/" + vanillaPath + ".png");
        }
        return ModJsArtStyle.recolor(source, rgb, specksOnly, dirty);
    }

    public static boolean[][] gear() {
        return ModJsArtStyle.gear();
    }

    public static boolean[][] disc(double radius) {
        return ModJsArtStyle.disc(radius);
    }

    public static BufferedImage asset(String kind, int rgb) {
        String path = "/assets/barelycore/textures/material/" + kind + ".png";
        try (var stream = ModJsMaterialTemplates.class.getResourceAsStream(path)) {
            BufferedImage image = stream == null ? null : javax.imageio.ImageIO.read(stream);
            if (image == null) throw new IllegalStateException("Missing or unreadable material template " + path);
            return ModJsArtStyle.recolor(image, rgb, false, false);
        } catch (java.io.IOException exception) {
            throw new IllegalStateException("Could not read material template " + path, exception);
        }
    }

    public static BufferedImage shape(boolean[][] mask, int rgb) {
        return ModJsArtStyle.shaped(mask, rgb);
    }

    /** The middle tone of a texture: the average of the pixels between its darkest quarter and brightest quarter. */
    public static Integer baseTone(BufferedImage image) {
        List<int[]> pixels = new ArrayList<>();
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int argb = image.getRGB(x, y);
                if ((argb >>> 24) > 200) {
                    int r = (argb >> 16) & 0xFF;
                    int g = (argb >> 8) & 0xFF;
                    int b = argb & 0xFF;
                    pixels.add(new int[] {r, g, b, (int) (0.299 * r + 0.587 * g + 0.114 * b)});
                }
            }
        }
        if (pixels.size() < 4) {
            return null;
        }
        pixels.sort((a, b) -> Integer.compare(a[3], b[3]));
        int from = pixels.size() / 4;
        int to = Math.max(from + 1, pixels.size() * 3 / 4);
        long r = 0;
        long g = 0;
        long b = 0;
        for (int i = from; i < to; i++) {
            r += pixels.get(i)[0];
            g += pixels.get(i)[1];
            b += pixels.get(i)[2];
        }
        int n = to - from;
        return ((int) (r / n) << 16) | ((int) (g / n) << 8) | (int) (b / n);
    }
}
