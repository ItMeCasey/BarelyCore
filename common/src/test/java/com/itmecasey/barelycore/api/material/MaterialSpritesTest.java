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
        var bundled32 = java.util.Set.of(
                MaterialForm.PLATE, MaterialForm.FABRIC_ROLL, MaterialForm.FIBERS, MaterialForm.CRYSTAL,
                MaterialForm.PRISM, MaterialForm.ESSENCE, MaterialForm.BOLT, MaterialForm.SPRING,
                MaterialForm.ROD, MaterialForm.WIRE, MaterialForm.GEAR, MaterialForm.RING,
                MaterialForm.FOIL, MaterialForm.COIN, MaterialForm.SEED);
        for (MaterialForm form : MaterialForm.values()) {
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(MaterialSprites.png(form, 0x808080)));
            int size = bundled32.contains(form) ? 32 : 16;
            assertEquals(size, image.getWidth(), form.name());
            assertEquals(size, image.getHeight(), form.name());
        }
    }

    @Test
    void drawnFormsUseOnlyNeutralGrayWhenGivenGray() throws Exception {
        for (MaterialForm form : new MaterialForm[] {MaterialForm.PLATE, MaterialForm.GEAR, MaterialForm.RING,
                MaterialForm.FABRIC_ROLL, MaterialForm.FIBERS, MaterialForm.FOIL, MaterialForm.SMALL_DUST,
                MaterialForm.COIN, MaterialForm.CRYSTAL, MaterialForm.PRISM, MaterialForm.ESSENCE,
                MaterialForm.BOLT, MaterialForm.SPRING, MaterialForm.ROD, MaterialForm.WIRE}) {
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
                MaterialForm.GEM, MaterialForm.DUST, MaterialForm.CRUSHED, MaterialForm.CLUMP, MaterialForm.SHARD,
                MaterialForm.STORAGE_BLOCK, MaterialForm.ORE, MaterialForm.DEEPSLATE_ORE,
                MaterialForm.RAW_BLOCK, MaterialForm.CRYSTAL_BLOCK, MaterialForm.BRICKS,
                MaterialForm.STRIPPED_LOG, MaterialForm.LEAVES}) {
            try (var input = getClass().getClassLoader().getResourceAsStream("assets/minecraft/textures/" + form.vanillaTexture() + ".png")) {
                if (input == null) continue;
                BufferedImage source = ImageIO.read(input), recolored = read(form);
                assertEquals(source.getWidth(), recolored.getWidth(), form.name());
                assertEquals(source.getHeight(), recolored.getHeight(), form.name());
                int[] before = pixels(source), after = pixels(recolored);
                boolean specks = form == MaterialForm.ORE || form == MaterialForm.DEEPSLATE_ORE;
                for (int i = 0; i < before.length; i++) {
                    assertEquals(before[i] >>> 24, after[i] >>> 24, form.name() + " alpha " + i);
                    if ((before[i] >>> 24) != 0 && specks && !colorful(before[i])) {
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
    void saplingUsesIndependentLeafAndLogColors() throws Exception {
        try (var input = getClass().getClassLoader().getResourceAsStream("assets/minecraft/textures/block/oak_sapling.png")) {
            if (input == null) return;
            BufferedImage source = ImageIO.read(input);
            BufferedImage defaultLog = ImageIO.read(new ByteArrayInputStream(
                    MaterialSprites.png(MaterialForm.SAPLING, 0x2EC4D6)));
            BufferedImage customLog = ImageIO.read(new ByteArrayInputStream(
                    MaterialSprites.png(MaterialForm.SAPLING, 0x2EC4D6, 0xD81E3C, MaterialEffect.NONE)));
            assertEquals(source.getWidth(), defaultLog.getWidth());
            assertEquals(source.getHeight(), defaultLog.getHeight());
            int leafMatches = 0, trunkChanged = 0;
            for (int y = 0; y < source.getHeight(); y++) {
                for (int x = 0; x < source.getWidth(); x++) {
                    int s = source.getRGB(x, y);
                    if ((s >>> 24) == 0) continue;
                    int r = (s >> 16) & 255, g = (s >> 8) & 255, b = s & 255;
                    boolean leaf = g > r + 2 && g > b + 4;
                    if (leaf) {
                        assertEquals(defaultLog.getRGB(x, y), customLog.getRGB(x, y));
                        leafMatches++;
                    } else if (defaultLog.getRGB(x, y) != customLog.getRGB(x, y)) {
                        trunkChanged++;
                    }
                }
            }
            assertTrue(leafMatches > 0 && trunkChanged > 0);
        }
    }

    @Test
    void animatedEffectsProduceVerticalStripsAndMcmeta() throws Exception {
        for (MaterialEffect effect : MaterialEffect.values()) {
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(MaterialSprites.png(MaterialForm.CRYSTAL, 0x40D472, effect)));
            assertEquals(32, image.getWidth(), effect.name());
            assertEquals(32 * effect.frames(), image.getHeight(), effect.name());
            String mcmeta = MaterialSprites.mcmeta(effect);
            if (!effect.isAnimated()) {
                assertEquals(null, mcmeta);
            } else {
                assertTrue(mcmeta.contains("\"frametime\":" + effect.frameTime()), effect.name());
                assertEquals(effect.interpolate(), mcmeta.contains("\"interpolate\":true"), effect.name());
            }
        }
    }

    @Test
    void compositeOresKeepHostRockUntouched() throws Exception {
        for (MaterialForm form : new MaterialForm[] {MaterialForm.NETHER_ORE, MaterialForm.END_ORE}) {
            try (var hostIn = getClass().getClassLoader().getResourceAsStream("assets/minecraft/textures/" + form.vanillaTexture() + ".png");
                 var speckIn = getClass().getClassLoader().getResourceAsStream("assets/minecraft/textures/block/iron_ore.png")) {
                if (hostIn == null || speckIn == null) continue;
                BufferedImage host = ImageIO.read(hostIn);
                BufferedImage speck = ImageIO.read(speckIn);
                BufferedImage out = ImageIO.read(new ByteArrayInputStream(MaterialSprites.png(form, 0x40D472)));
                assertEquals(host.getWidth(), out.getWidth());
                assertEquals(host.getHeight(), out.getHeight());
                int kept = 0, recolored = 0;
                for (int y = 0; y < host.getHeight(); y++) {
                    for (int x = 0; x < host.getWidth(); x++) {
                        int sp = speck.getRGB(x, y);
                        if ((sp >>> 24) > 0 && colorful(sp)) {
                            recolored++;
                        } else {
                            assertEquals(host.getRGB(x, y), out.getRGB(x, y), form.name() + " host " + x + "," + y);
                            kept++;
                        }
                    }
                }
                assertTrue(kept > 0 && recolored > 0, form.name());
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

    @Test
    void allVariantsProduceDistinctValidPngs() throws Exception {
        for (MaterialForm form : new MaterialForm[] {MaterialForm.CRYSTAL, MaterialForm.PRISM, MaterialForm.ESSENCE,
                MaterialForm.SEED, MaterialForm.SAPLING, MaterialForm.LEAVES, MaterialForm.ORE,
                MaterialForm.DEEPSLATE_ORE, MaterialForm.NETHER_ORE, MaterialForm.END_ORE,
                MaterialForm.GEM, MaterialForm.LOG, MaterialForm.STRIPPED_LOG, MaterialForm.PLANKS}) {
            int count = MaterialSprites.variantCount(form);
            assertTrue(count > 1, form.name());
            int expectedSize = (form == MaterialForm.CRYSTAL || form == MaterialForm.PRISM
                    || form == MaterialForm.ESSENCE || form == MaterialForm.SEED) ? 32 : 16;
            byte[] first = MaterialSprites.png(form, 0x40D472, MaterialItem.NO_SECONDARY_COLOR, MaterialEffect.NONE, 0);
            BufferedImage firstImg = ImageIO.read(new ByteArrayInputStream(first));
            assertEquals(expectedSize, firstImg.getWidth(), form.name());
            assertEquals(expectedSize, firstImg.getHeight(), form.name());
            byte[] wrapped = MaterialSprites.png(form, 0x40D472, MaterialItem.NO_SECONDARY_COLOR, MaterialEffect.NONE, count);
            assertTrue(Arrays.equals(first, wrapped), form.name() + " wrap");
            for (int v = 1; v < count; v++) {
                byte[] next = MaterialSprites.png(form, 0x40D472, MaterialItem.NO_SECONDARY_COLOR, MaterialEffect.NONE, v);
                BufferedImage img = ImageIO.read(new ByteArrayInputStream(next));
                assertEquals(expectedSize, img.getWidth(), form.name() + " v" + v);
                assertEquals(expectedSize, img.getHeight(), form.name() + " v" + v);
                assertFalse(Arrays.equals(first, next), form.name() + " v" + v + " should differ from v0");
            }
        }
    }

    @Test
    void seedsSupportTwoToneSecondaryColor() throws Exception {
        for (int v : new int[] {2, 3}) {
            BufferedImage a = ImageIO.read(new ByteArrayInputStream(
                    MaterialSprites.png(MaterialForm.SEED, 0xE8962C, 0x6B4A2E, MaterialEffect.NONE, v)));
            BufferedImage b = ImageIO.read(new ByteArrayInputStream(
                    MaterialSprites.png(MaterialForm.SEED, 0xE8962C, 0x40D472, MaterialEffect.NONE, v)));
            int same = 0, changed = 0;
            for (int y = 0; y < a.getHeight(); y++) {
                for (int x = 0; x < a.getWidth(); x++) {
                    if ((a.getRGB(x, y) >>> 24) == 0) continue;
                    if (a.getRGB(x, y) == b.getRGB(x, y)) same++;
                    else changed++;
                }
            }
            assertTrue(same > 0 && changed > 0, "seed v" + v);
        }
    }

    @Test
    void logTopUsesTwoToneBarkRimAndHeartwoodRings() throws Exception {
        BufferedImage a = ImageIO.read(new ByteArrayInputStream(
                MaterialSprites.pngTop(MaterialForm.LOG, 0x5E4026, 0xB88B58, MaterialEffect.NONE, 0)));
        BufferedImage b = ImageIO.read(new ByteArrayInputStream(
                MaterialSprites.pngTop(MaterialForm.LOG, 0x5E4026, 0x4AC2CC, MaterialEffect.NONE, 0)));
        assertEquals(16, a.getWidth());
        assertEquals(16, a.getHeight());
        int innerChanged = 0;
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                boolean rim = x == 0 || x == 15 || y == 0 || y == 15;
                if (rim) {
                    assertEquals(a.getRGB(x, y), b.getRGB(x, y), "rim " + x + "," + y);
                } else if (a.getRGB(x, y) != b.getRGB(x, y)) {
                    innerChanged++;
                }
            }
        }
        assertTrue(innerChanged > 0);
        assertThrows(IllegalArgumentException.class, () ->
                MaterialSprites.pngTop(MaterialForm.PLANKS, 0x5E4026, 0xB88B58, MaterialEffect.NONE, 0));
    }

    @Test
    void birchSaplingSeparatesBarkTrunkFromLeaves() throws Exception {
        BufferedImage a = ImageIO.read(new ByteArrayInputStream(
                MaterialSprites.png(MaterialForm.SAPLING, 0xE8B93C, 0xD8D0BE, MaterialEffect.NONE, 1)));
        BufferedImage b = ImageIO.read(new ByteArrayInputStream(
                MaterialSprites.png(MaterialForm.SAPLING, 0xE8B93C, 0x4A3121, MaterialEffect.NONE, 1)));
        int leaves = 0, trunk = 0;
        for (int y = 0; y < a.getHeight(); y++) {
            for (int x = 0; x < a.getWidth(); x++) {
                if ((a.getRGB(x, y) >>> 24) == 0) continue;
                if (a.getRGB(x, y) == b.getRGB(x, y)) leaves++;
                else trunk++;
            }
        }
        assertEquals(76, leaves);
        assertEquals(22, trunk);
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
