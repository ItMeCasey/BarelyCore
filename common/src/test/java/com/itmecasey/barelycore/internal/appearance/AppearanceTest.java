package com.itmecasey.barelycore.internal.appearance;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Properties;
import org.junit.jupiter.api.Test;

class AppearanceTest {
    private static final int GRAY = 0xFF808080;
    private final Appearance noisy = Appearance.DEFAULT.withNoise(true);

    @Test
    void theDefaultIsAPlainOpaquePanel() {
        assertFalse(Appearance.DEFAULT.patterned());
        assertEquals(GRAY, Appearance.DEFAULT.faded(GRAY));
    }

    @Test
    void noiseIsStableAndStaysInRange() {
        int[] first = noisy.pixels(GRAY, 64, 48);
        assertArrayEquals(first, noisy.pixels(GRAY, 64, 48));
        boolean varied = false;
        for (int pixel : first) {
            assertTrue(Math.abs((pixel & 0xFF) - 0x80) <= 14);
            varied |= pixel != GRAY;
        }
        assertTrue(varied);
    }

    @Test
    void zeroDensityLeavesThePanelFlat() {
        for (int pixel : noisy.withDensity(0).pixels(GRAY, 32, 32)) {
            assertEquals(GRAY, pixel);
        }
    }

    @Test
    void grainMakesSquares() {
        int[] pixels = noisy.withGrain(4).pixels(GRAY, 16, 16);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                assertEquals(pixels[y / 4 * 4 * 16 + x / 4 * 4], pixels[y * 16 + x]);
            }
        }
    }

    @Test
    void theGradientFollowsItsDirection() {
        Appearance right = Appearance.DEFAULT.withGradient(100);
        int[] across = right.pixels(GRAY, 50, 20);
        assertTrue((across[49] & 0xFF) > (across[0] & 0xFF) + 100);
        assertEquals(across[0], across[19 * 50]);
        int[] down = right.withDirection(90).pixels(GRAY, 50, 20);
        assertTrue((down[19 * 50] & 0xFF) > (down[0] & 0xFF) + 100);
    }

    @Test
    void opacityScalesAlpha() {
        assertEquals(0x7F808080, Appearance.DEFAULT.withOpacity(50).faded(GRAY));
        assertEquals(30, Appearance.DEFAULT.withOpacity(0).opacity());
    }

    @Test
    void settingsSurviveSavingAndBadFilesGiveDefaults() {
        Appearance chosen = new Appearance(true, 0x3FE08A, 70, true, 40, 55, 3, 25, 135);
        assertEquals(chosen, Appearance.read(chosen.write()));
        assertEquals(Appearance.DEFAULT, Appearance.read(new Properties()));
    }
}
