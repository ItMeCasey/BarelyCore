package com.itmecasey.barelycore;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.itmecasey.barelycore.api.gui.GuiMath;
import com.itmecasey.barelycore.api.layout.Dock;
import com.itmecasey.barelycore.api.layout.FaceLabel;
import com.itmecasey.barelycore.api.layout.GlyphSidePanelLayout;
import com.itmecasey.barelycore.api.layout.Rect;
import com.itmecasey.barelycore.api.layout.UpgradeStripLayout;
import com.itmecasey.barelycore.api.theme.Theme;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class BarelyCoreCommonTest {
    @Test
    void countsStayShort() {
        assertEquals("950", GuiMath.compact(950));
        assertEquals("1k", GuiMath.compact(1000));
        assertEquals("1.2k", GuiMath.compact(1250));
        assertEquals("34k", GuiMath.compact(34_999));
        assertEquals("5.6M", GuiMath.compact(5_600_000));
        assertEquals("9.2Q", GuiMath.compact(Long.MAX_VALUE));
    }

    @Test
    void scrollThumbFitsItsTrack() {
        assertEquals(100, GuiMath.thumbSize(100, 5, 3));
        assertEquals(50, GuiMath.thumbSize(100, 5, 10));
        assertEquals(8, GuiMath.thumbSize(100, 5, 10_000));
    }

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
    void newUpgradeStripIsLevelWithThePanelAndOneGapFromIt() {
        UpgradeStripLayout strip = UpgradeStripLayout.beside(176, 4);
        assertEquals(new Rect(176 + Dock.GAP, 0, UpgradeStripLayout.WIDTH, new UpgradeStripLayout(176, 4).bounds().height()),
                strip.bounds());
        assertEquals(new UpgradeStripLayout(176, 4).slot(2).move(1, -UpgradeStripLayout.Y), strip.slot(2));
        assertEquals(6, new UpgradeStripLayout(176, 4).bounds().y());
    }

    @Test
    void sidesOnlyWindowHasTheSixFacesAndNothingElse() {
        GlyphSidePanelLayout sides = GlyphSidePanelLayout.sidesOnly();
        assertEquals(6, sides.clickable().size());
        for (FaceLabel face : FaceLabel.values()) {
            Rect box = sides.face(face);
            assertTrue(box.x() >= 5 && box.y() >= 5 && box.right() <= sides.width() - 5 && box.bottom() <= sides.height() - 5);
            assertEquals(GlyphSidePanelLayout.Part.FACE, sides.hit(box.x() + 1, box.y() + 1).part());
        }
        for (int x = 0; x < sides.width(); x++) {
            for (int y = 0; y < sides.height(); y++) {
                var part = sides.hit(x, y).part();
                assertTrue(part == GlyphSidePanelLayout.Part.FACE || part == GlyphSidePanelLayout.Part.NOTHING);
            }
        }
    }

    @Test
    void panelDocksLeftWhenThereIsRoomAndRightOtherwise() {
        Dock left = Dock.beside(200, 176, 0, 96, 16);
        assertTrue(left.left());
        assertEquals(182, left.toggleX());
        assertEquals(84, left.windowX());
        Dock right = Dock.beside(50, 176, 27, 96, 16);
        assertFalse(right.left());
        assertEquals(32, right.toggleX());
        assertEquals(255, right.windowX());
    }

    @Test
    void barsAndColors() {
        assertEquals(0, GuiMath.filled(0, 100, 50));
        assertEquals(1, GuiMath.filled(1, 100_000, 50));
        assertEquals(50, GuiMath.filled(500, 100, 50));
        assertEquals(0.0, GuiMath.fraction(5, 0));
        assertEquals(0xFF808080, GuiMath.mix(0xFF000000, 0xFFFFFFFF, 0.5));
    }

    @Test
    void themeColors() {
        assertEquals(0xFF102030, Theme.parseColor("#102030"));
        assertEquals(0x80FFFFFF, Theme.parseColor("#80FFFFFF"));
        assertNull(Theme.parseColor("102030"));
        assertNull(Theme.parseColor("#12345"));
        Theme changed = Theme.LIGHT.with("x", Map.of(Theme.Color.PANEL, 1));
        assertEquals(1, changed.color(Theme.Color.PANEL));
        assertEquals(0xFFE6E6EF, Theme.LIGHT.color(Theme.Color.PANEL));
        for (Theme.Color color : Theme.Color.values()) {
            Theme.DARK.color(color);
            Theme.MEDIUM.color(color);
        }
    }

    @Test
    void sharedTintedBucketAssetsExist() throws Exception {
        try (var model = BarelyCoreCommonTest.class.getResourceAsStream("/assets/barelycore/models/item/tinted_bucket.json");
                var texture = BarelyCoreCommonTest.class.getResourceAsStream("/assets/barelycore/textures/item/tinted_bucket_fluid.png")) {
            assertNotNull(model);
            assertNotNull(texture);
            String json = new String(model.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
            assertTrue(json.contains("\"layer0\": \"minecraft:item/bucket\""));
            assertTrue(json.contains("\"layer1\": \"barelycore:item/tinted_bucket_fluid\""));
        }
    }
}
