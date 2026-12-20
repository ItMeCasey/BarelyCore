package com.itmecasey.barelycore.internal.theme;

import com.itmecasey.barelycore.api.theme.Theme;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ThemePackParserTest {
    @Test
    void parsesFullCustomThemeSchema() {
        String json = """
                {
                  "id": "midnight",
                  "name": "Midnight Indigo",
                  "base": "dark",
                  "colors": {
                    "panel": "#2E2A46",
                    "border": "#544E7C",
                    "accent": "#F2B33D"
                  },
                  "sprites": {
                    "button": "barelycore:textures/gui/vanilla/widget/button.png",
                    "button_highlighted": "barelycore:textures/gui/vanilla/widget/button_highlighted.png"
                  }
                }
                """;
        var parsed = ThemePackParser.parse("fallback", json);
        assertEquals("midnight", parsed.theme().id());
        assertEquals("Midnight Indigo", parsed.displayName());
        assertEquals(0xFF2E2A46, parsed.theme().color(Theme.Color.PANEL));
        assertEquals(0xFF544E7C, parsed.theme().color(Theme.Color.BORDER));
        assertEquals(0xFFF2B33D, parsed.theme().color(Theme.Color.ACCENT));
        // Unspecified colors inherit from base (dark)
        assertEquals(Theme.DARK.color(Theme.Color.TEXT), parsed.theme().color(Theme.Color.TEXT));
        assertEquals(2, parsed.sprites().size());
        assertEquals("barelycore:textures/gui/vanilla/widget/button.png", parsed.sprites().get("button"));
    }

    @Test
    void parsesLegacyFlatOverrideFormat() {
        String json = """
                {
                  "panel": "#102030",
                  "accent": "#80AABBCC"
                }
                """;
        var parsed = ThemePackParser.parse("light", json);
        assertEquals("light", parsed.theme().id());
        assertNull(parsed.displayName());
        assertEquals(0xFF102030, parsed.theme().color(Theme.Color.PANEL));
        assertEquals(0x80AABBCC, parsed.theme().color(Theme.Color.ACCENT));
        assertEquals(Theme.LIGHT.color(Theme.Color.BORDER), parsed.theme().color(Theme.Color.BORDER));
        assertTrue(parsed.sprites().isEmpty());
    }
}
