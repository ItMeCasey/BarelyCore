package com.itmecasey.barelycore.internal.theme;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.itmecasey.barelycore.api.theme.Theme.Color;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

class ShippedThemesTest {
    private static final List<String> IDS = List.of("blueprint", "copper_age", "deep_dark", "spellbook", "terminal",
            "circuit_board", "stained_glass", "cherry_grove", "end_void", "blackstone_forge", "neon_80s", "green_crt");
    private static final List<String> PARTS = List.of("panel", "slot", "button", "button_hovered", "button_selected",
            "field", "popup", "scroll_track", "scroll_thumb", "scroll_thumb_selected", "checkbox", "check", "radio",
            "radio_dot", "knob", "knob_off", "bar", "bar_fill");

    private static ThemePackParser.ParsedTheme load(String id) throws IOException {
        try (var in = ShippedThemesTest.class.getResourceAsStream("/assets/barelycore/themes/" + id + ".json")) {
            assertNotNull(in, id);
            return ThemePackParser.parse(id, new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }
    }

    @Test
    void everyThemeHasEveryPartAndEveryTexture() throws IOException {
        for (String id : IDS) {
            var theme = load(id);
            assertEquals(id, theme.theme().id());
            assertNotNull(theme.displayName());
            for (String part : PARTS) {
                assertNotNull(theme.look().part(part), id + " has no " + part);
            }
            for (ThemePart part : theme.look().parts().values()) {
                texture(id, part.texture());
            }
            for (ThemeEffect effect : theme.look().effects()) {
                if (effect.part() != null) {
                    texture(id, effect.part().texture());
                }
            }
        }
    }

    private static void texture(String id, String texture) {
        String path = "/assets/" + texture.replaceFirst(":", "/");
        assertNotNull(ShippedThemesTest.class.getResource(path), id + " misses " + path);
    }

    @Test
    void textCanBeRead() throws IOException {
        for (String id : IDS) {
            var theme = load(id).theme();
            int panel = theme.color(Color.PANEL);
            assertTrue(contrast(panel, theme.color(Color.TEXT)) >= 4.5, id + " text");
            assertTrue(contrast(panel, theme.color(Color.TEXT_MUTED)) >= 4.5, id + " muted text");
        }
    }

    private static double contrast(int one, int two) {
        double a = light(one);
        double b = light(two);
        return (Math.max(a, b) + 0.05) / (Math.min(a, b) + 0.05);
    }

    private static double light(int argb) {
        double sum = 0;
        double[] weight = {0.0722, 0.7152, 0.2126};
        for (int i = 0; i < 3; i++) {
            double v = (argb >> 8 * i & 0xFF) / 255.0;
            sum += weight[i] * (v <= 0.04045 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4));
        }
        return sum;
    }

    @Test
    void bordersKeepTheirPixelsAndTheMiddleRepeats() {
        // One row: border 1, middle 2 and 3, border 4.
        ThemeImage source = new ThemeImage(4, 1, new int[] {1, 2, 3, 4});
        ThemePart tiled = new ThemePart("x", 1, 0, 1, 0, false);
        assertEquals(List.of(1, 2, 3, 2, 3, 4), row(tiled.fit(source, 6, 1)));
        assertEquals(List.of(1, 2, 2, 3, 3, 4), row(new ThemePart("x", 1, 0, 1, 0, true).fit(source, 6, 1)));
        assertEquals(List.of(1, 4), row(tiled.fit(source, 2, 1)));
        assertEquals(1, tiled.fit(source, 1, 1).width());
    }

    private static List<Integer> row(ThemeImage image) {
        return java.util.Arrays.stream(image.pixels()).boxed().toList();
    }

    @Test
    void clearPixelsLeaveWhatIsUnder() {
        ThemeImage under = ThemeImage.filled(2, 1, 0xFF102030);
        under.put(new ThemeImage(1, 1, new int[] {0}), 0, 0);
        under.put(new ThemeImage(1, 1, new int[] {0xFF445566}), 1, 0);
        under.put(ThemeImage.filled(3, 3, 0xFFFFFFFF), 5, 5);
        assertEquals(List.of(0xFF102030, 0xFF445566), row(under));
    }
}
