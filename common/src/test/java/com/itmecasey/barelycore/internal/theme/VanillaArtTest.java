package com.itmecasey.barelycore.internal.theme;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class VanillaArtTest {
    private static final VanillaArt.Look LOOK = new VanillaArt.Look() {
        @Override
        public ThemeImage panel(int width, int height) {
            return ThemeImage.filled(width, height, 0xFF100000);
        }

        @Override
        public ThemeImage slot() {
            return ThemeImage.filled(18, 18, 0xFF200000);
        }

        @Override
        public ThemeImage field(int width, int height) {
            return ThemeImage.filled(width, height, 0xFF300000);
        }

        @Override
        public int panelColor() {
            return 0xFF100000;
        }

        @Override
        public int slotColor() {
            return 0xFF400000;
        }

        @Override
        public int edgeColor() {
            return 0xFF500000;
        }

        @Override
        public int markColor() {
            return 0xFF600000;
        }
    };

    private static void fill(ThemeImage image, int left, int top, int right, int bottom, int argb) {
        for (int y = top; y < bottom; y++) {
            for (int x = left; x < right; x++) {
                image.pixels()[y * image.width() + x] = argb;
            }
        }
    }

    private static void box(ThemeImage image, int x, int y, int size) {
        fill(image, x, y, x + size, y + size, 0xFF8B8B8B);
        fill(image, x, y, x + size - 1, y + 1, 0xFF373737);
        fill(image, x, y, x + 1, y + size - 1, 0xFF373737);
        fill(image, x + 1, y + size - 1, x + size, y + size, 0xFFFFFFFF);
        fill(image, x + size - 1, y + 1, x + size, y + size, 0xFFFFFFFF);
    }

    private static ThemeImage container() {
        ThemeImage image = ThemeImage.blank(128, 128);
        fill(image, 0, 0, 100, 90, 0xFF000000);
        fill(image, 1, 1, 99, 89, 0xFFC6C6C6);
        fill(image, 97, 1, 99, 89, 0xFF555555);
        fill(image, 1, 87, 99, 89, 0xFF555555);
        box(image, 10, 10, 18);
        box(image, 40, 10, 26);
        fill(image, 20, 60, 24, 64, 0xFF00FF00);
        fill(image, 30, 60, 34, 64, 0xFF8B8B8B);
        return image;
    }

    @Test
    void repaintsPanelSlotsAndArrows() {
        ThemeImage out = VanillaArt.container(container(), LOOK);
        assertEquals(0xFF100000, out.at(5, 50), "panel");
        assertEquals(0xFF100000, out.at(0, 0), "frame");
        assertEquals(0xFF200000, out.at(15, 15), "slot");
        assertEquals(0xFF200000, out.at(27, 27), "slot corner");
        assertEquals(0xFF300000, out.at(50, 20), "large slot");
        assertEquals(0xFF00FF00, out.at(21, 61), "a picture in color stays");
        assertEquals(0xFF600000, out.at(31, 61), "arrow");
        assertEquals(0, out.at(110, 110), "outside the panel");
    }

    @Test
    void clearsThePanelColorBehindOverlays() {
        ThemeImage image = ThemeImage.filled(20, 20, 0xFFC6C6C6);
        image.pixels()[15] = 0xFFFFFFFF;
        ThemeImage out = VanillaArt.overlays(image, 10, 12, 18);
        assertEquals(0xFFC6C6C6, out.at(5, 5), "the panel");
        assertEquals(0xFFFFFFFF, out.at(15, 0), "the arrow");
        assertEquals(0, out.at(12, 5), "beside the panel");
        assertEquals(0, out.at(5, 13), "under the panel");
        assertEquals(0xFFC6C6C6, out.at(12, 19), "past the end");
    }

    @Test
    void leavesOtherArtAlone() {
        assertNull(VanillaArt.container(ThemeImage.filled(128, 128, 0xFF224466), LOOK));
        assertNull(VanillaArt.container(ThemeImage.blank(128, 128), LOOK));
    }

    @Test
    void darkensOnlyBrightButtons() {
        ThemeImage dark = ThemeImage.filled(4, 4, 0xFF202020);
        assertEquals(dark, VanillaArt.forWhiteText(dark, 0.4));
        int gray = VanillaArt.forWhiteText(ThemeImage.filled(4, 4, 0xFFE0E0E0), 0.4).at(0, 0) & 0xFF;
        assertEquals(102, gray, 1);
    }
}
