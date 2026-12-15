package com.itmecasey.barelycore.api.material;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.util.Arrays;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

class MaterialSpritesTest {
    @Test
    void everyFormProducesAPngAtItsTemplateSize() throws Exception {
        for (MaterialForm form : MaterialForm.values()) {
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(MaterialSprites.png(form, 0x808080)));
            int size = form == MaterialForm.PLATE || form == MaterialForm.FABRIC_ROLL ? 32 : 16;
            assertEquals(size, image.getWidth(), form.name());
            assertEquals(size, image.getHeight(), form.name());
        }
    }

    @Test
    void drawnFormsUseOnlyNeutralGrayWhenGivenGray() throws Exception {
        for (MaterialForm form : new MaterialForm[] {MaterialForm.PLATE, MaterialForm.GEAR, MaterialForm.RING,
                MaterialForm.FABRIC_ROLL, MaterialForm.FOIL, MaterialForm.SMALL_DUST, MaterialForm.COIN}) {
            BufferedImage image = read(form);
            for (int pixel : pixels(image)) if ((pixel >>> 24) != 0) {
                assertEquals(pixel >>> 16 & 255, pixel >>> 8 & 255, form.name());
                assertEquals(pixel >>> 8 & 255, pixel & 255, form.name());
            }
        }
    }

    @Test
    void grayscaleInputRetainsRecoloredTexturePixelsAndAlpha() throws Exception {
        for (MaterialForm form : new MaterialForm[] {MaterialForm.INGOT, MaterialForm.NUGGET, MaterialForm.RAW,
                MaterialForm.GEM, MaterialForm.DUST, MaterialForm.ROD, MaterialForm.WIRE, MaterialForm.CRUSHED,
                MaterialForm.CLUMP, MaterialForm.SHARD, MaterialForm.STORAGE_BLOCK, MaterialForm.ORE}) {
            try (var input = getClass().getClassLoader().getResourceAsStream("assets/minecraft/textures/" + form.vanillaTexture() + ".png")) {
                if (input == null) continue;
                BufferedImage source = ImageIO.read(input), recolored = read(form);
                assertEquals(source.getWidth(), recolored.getWidth(), form.name());
                assertEquals(source.getHeight(), recolored.getHeight(), form.name());
                int[] before = pixels(source), after = pixels(recolored);
                for (int i = 0; i < before.length; i++) {
                    assertEquals(before[i] >>> 24, after[i] >>> 24, form.name() + " alpha " + i);
                    if ((before[i] >>> 24) != 0 && form == MaterialForm.ORE && !colorful(before[i])) {
                        assertEquals(before[i] & 0xFFFFFF, after[i] & 0xFFFFFF, form.name() + " host rock " + i);
                    } else if ((after[i] >>> 24) != 0) {
                        assertEquals(after[i] >>> 16 & 255, after[i] >>> 8 & 255, form.name() + " grayscale red/green " + i);
                        assertEquals(after[i] >>> 8 & 255, after[i] & 255, form.name() + " grayscale green/blue " + i);
                    }
                }
            }
        }
    }

    @Test
    void fabricRollCanBeColoredAndRejectsAlphaInRgbArgument() throws Exception {
        BufferedImage image = ImageIO.read(new ByteArrayInputStream(MaterialSprites.png(MaterialForm.FABRIC_ROLL, 0xD81E3C)));
        assertTrue(Arrays.stream(pixels(image)).anyMatch(pixel -> (pixel >>> 24) != 0 && (pixel >>> 16 & 255) != (pixel >>> 8 & 255)));
        assertFalse(Arrays.stream(pixels(image)).allMatch(pixel -> (pixel >>> 24) == 0));
        assertThrows(IllegalArgumentException.class, () -> MaterialSprites.png(MaterialForm.INGOT, 0xFF123456));
    }

    @Test
    void materialColorSamplerUsesMiddleLuminanceQuartiles() {
        BufferedImage source = new BufferedImage(4, 1, BufferedImage.TYPE_INT_ARGB);
        source.setRGB(0, 0, 0xFF000000); source.setRGB(1, 0, 0xFF204060);
        source.setRGB(2, 0, 0xFF6080A0); source.setRGB(3, 0, 0xFFFFFFFF);
        assertEquals(0x406080, MaterialSprites.sampleColor(source));
    }

    private static BufferedImage read(MaterialForm form) throws Exception {
        return ImageIO.read(new ByteArrayInputStream(MaterialSprites.png(form, 0x808080)));
    }

    private static int[] pixels(BufferedImage image) {
        return image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth());
    }

    private static boolean colorful(int pixel) {
        int red = pixel >>> 16 & 255, green = pixel >>> 8 & 255, blue = pixel & 255;
        return Math.max(red, Math.max(green, blue)) - Math.min(red, Math.min(green, blue)) > 14;
    }
}
