package com.itmecasey.barelycore.api.material;

import java.awt.image.BufferedImage;
import com.itmecasey.barelycore.internal.material.ModJsMaterialTemplates;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

import java.util.Locale;
import javax.imageio.ImageIO;

/** Generates material sprites by recoloring vanilla art through a five-tone ramp and drawing pixel-art forms. */
public final class MaterialSprites {
    private MaterialSprites() { }

    /** Returns PNG bytes for a form tinted with a 24-bit RGB color. */
    public static byte[] png(MaterialForm form, int rgb) {
        if (form == null) throw new NullPointerException("form");
        if ((rgb & 0xFF000000) != 0) throw new IllegalArgumentException("Material color must be 24-bit RGB");
        BufferedImage image = switch (form) {
            case RING -> ModJsMaterialTemplates.shape(ring(), rgb);
            case SMALL_DUST -> smallDust(rgb);
            case FOIL -> ModJsMaterialTemplates.shape(foil(), rgb);
            case FABRIC_ROLL, PLATE -> ModJsMaterialTemplates.asset(form.name().toLowerCase(Locale.ROOT), rgb);
            case GEAR -> ModJsMaterialTemplates.shape(ModJsMaterialTemplates.gear(), rgb);
            case COIN -> ModJsMaterialTemplates.shape(ModJsMaterialTemplates.disc(5.2), rgb);
            default -> ModJsMaterialTemplates.recolored(form.vanillaTexture(), rgb,
                    form == MaterialForm.ORE, form == MaterialForm.DIRTY_DUST);
        };
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            ImageIO.write(image, "png", output);
            return output.toByteArray();
        } catch (IOException exception) {
            throw new IllegalStateException("Could not encode material sprite", exception);
        }
    }

    private static boolean[][] ring() {
        boolean[][] outer = ModJsMaterialTemplates.disc(6.4), inner = ModJsMaterialTemplates.disc(3.2);
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) outer[y][x] &= !inner[y][x];
        return outer;
    }

    private static BufferedImage smallDust(int rgb) {
        BufferedImage dust = ModJsMaterialTemplates.recolored(MaterialForm.DUST.vanillaTexture(), rgb, false, false);
        int width = dust.getWidth();
        int height = dust.getHeight();
        int scaledWidth = Math.max(1, width * 2 / 3);
        int scaledHeight = Math.max(1, height * 2 / 3);
        BufferedImage sprite = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        var graphics = sprite.createGraphics();
        try {
            graphics.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,
                    java.awt.RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            graphics.drawImage(dust, (width - scaledWidth) / 2, (height - scaledHeight) / 2,
                    scaledWidth, scaledHeight, null);
        } finally {
            graphics.dispose();
        }
        return sprite;
    }

    private static boolean[][] foil() {
        boolean[][] mask = new boolean[16][16];
        for (int y = 4; y <= 11; y++) for (int x = 3; x <= 12; x++) mask[y][x] = true;
        mask[4][12] = mask[5][12] = mask[4][11] = false;
        return mask;
    }

    /** Samples the average RGB color from a texture's middle two luminance quartiles. */
    public static int sampleColor(BufferedImage image) {
        if (image == null) throw new NullPointerException("image");
        Integer color = ModJsMaterialTemplates.baseTone(image);
        return color == null ? 0x808080 : color;
    }
}
