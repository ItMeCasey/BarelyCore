package com.itmecasey.barelycore;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.itmecasey.barelycore.api.gui.GuiMath;
import com.itmecasey.barelycore.api.layout.Dock;
import com.itmecasey.barelycore.api.layout.GlyphSidePanelLayout;
import com.itmecasey.barelycore.api.layout.Rect;
import com.itmecasey.barelycore.api.layout.UpgradeStripLayout;
import com.itmecasey.barelycore.api.theme.Theme;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class BarelyCoreCommonTest {
    @Test
    void sidePanelPartsDoNotOverlapAndHitThemselves() {
        for (int tabs = 1; tabs <= 5; tabs++) {
            GlyphSidePanelLayout layout = new GlyphSidePanelLayout(tabs);
            List<Rect> parts = layout.clickable();
            Rect window = new Rect(0, 0, GlyphSidePanelLayout.WIDTH, GlyphSidePanelLayout.HEIGHT);
            for (int i = 0; i < parts.size(); i++) {
                Rect part = parts.get(i);
                assertTrue(window.contains(part.x(), part.y()) && window.contains(part.right() - 1, part.bottom() - 1));
                assertFalse(layout.hit(part.x(), part.y()).equals(GlyphSidePanelLayout.Hit.NOTHING));
                for (int j = i + 1; j < parts.size(); j++) {
                    assertFalse(part.overlaps(parts.get(j)), part + " overlaps " + parts.get(j));
                }
            }
        }
    }

    @Test
    void upgradeSlotsStayInsideTheStrip() {
        UpgradeStripLayout strip = new UpgradeStripLayout(176, 4);
        assertEquals(177, strip.bounds().x());
        assertFalse(strip.button().overlaps(strip.slot(0)));
        assertTrue(strip.slot(3).bottom() <= strip.bounds().bottom());
    }

    @Test
    void panelDocksLeftWhenThereIsRoomAndRightOtherwise() {
        Dock left = Dock.beside(200, 176, 0, 96, 16);
        assertTrue(left.left());
        assertEquals(184, left.toggleX());
        assertEquals(88, left.windowX());
        Dock right = Dock.beside(50, 176, 27, 96, 16);
        assertFalse(right.left());
        assertEquals(253, right.toggleX());
        assertEquals(269, right.windowX());
    }

    @Test
    void barsAndArrows() {
        assertEquals(0, GuiMath.filled(0, 100, 50));
        assertEquals(1, GuiMath.filled(1, 100_000, 50));
        assertEquals(50, GuiMath.filled(500, 100, 50));
        assertEquals(0.0, GuiMath.fraction(5, 0));
        assertEquals(17 / 6, GuiMath.arrowHalfHeight(0, 24, 17));
        assertEquals(1, GuiMath.arrowHalfHeight(23, 24, 17));
    }

    @Test
    void themeColors() {
        assertEquals(0xFF102030, Theme.parseColor("#102030"));
        assertEquals(0x80FFFFFF, Theme.parseColor("#80FFFFFF"));
        assertNull(Theme.parseColor("102030"));
        assertNull(Theme.parseColor("#12345"));
        Theme changed = Theme.LIGHT.with("x", Map.of(Theme.Color.PANEL, 1));
        assertEquals(1, changed.color(Theme.Color.PANEL));
        assertEquals(0xFFC6C6C6, Theme.LIGHT.color(Theme.Color.PANEL));
        for (Theme.Color color : Theme.Color.values()) {
            Theme.DARK.color(color);
            Theme.MEDIUM.color(color);
        }
    }
}
