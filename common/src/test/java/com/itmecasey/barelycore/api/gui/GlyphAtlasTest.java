package com.itmecasey.barelycore.api.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.itmecasey.barelycore.internal.theme.GlyphArt;
import com.itmecasey.barelycore.internal.theme.ThemeImage;
import java.lang.reflect.Modifier;
import java.util.HashSet;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

class GlyphAtlasTest {
    @Test
    void everyConstantHasOneCellAndTheImageHoldsThemAll() throws Exception {
        var cells = new HashSet<Integer>();
        for (var field : Glyph.class.getFields()) {
            if (field.getType() != Glyph.class || !Modifier.isStatic(field.getModifiers())) continue;
            Glyph glyph = (Glyph) field.get(null);
            assertEquals(field.getName().toLowerCase(java.util.Locale.ROOT), glyph.name());
            cells.add(glyph.atlasCell());
        }
        assertEquals(Glyph.ATLAS.size(), cells.size());
        assertEquals(false, cells.contains(-1));
        try (var stream = Glyph.class.getResourceAsStream("/assets/barelycore/textures/gui/glyphs.png")) {
            var image = ImageIO.read(stream);
            int rows = (Glyph.ATLAS.size() + Glyph.ATLAS_COLUMNS - 1) / Glyph.ATLAS_COLUMNS;
            assertEquals(Glyph.ATLAS_COLUMNS * Glyph.ATLAS_CELL, image.getWidth());
            assertEquals(rows * Glyph.ATLAS_CELL, image.getHeight());
        }
    }

    @Test
    void packsReplaceOneIconOrTheAtlasAndNewIconsKeepTheirLook() {
        var images = new java.util.HashMap<String, ThemeImage>();
        // A pack's atlas from when there were 100 icons, drawn at twice the size.
        ThemeImage old = ThemeImage.blank(512, 13 * 64);
        for (int cell = 0; cell < 100; cell++) {
            old.pixels()[(cell / 8 * 64 + 5) * 512 + cell % 8 * 64 + 5] = 0xFFFFFFFF;
        }
        images.put(GlyphArt.ATLAS, old);
        images.put("barelycore:textures/gui/glyph/sort.png", ThemeImage.blank(16, 16));
        assertEquals(new GlyphArt("barelycore:textures/gui/glyph/sort.png", 0, 0, 16, 16, 16, 16), GlyphArt.find(Glyph.SORT, images::get));
        assertEquals(new GlyphArt(GlyphArt.ATLAS, 64, 0, 64, 64, 512, 832), GlyphArt.find(Glyph.ACTION_COPY, images::get));
        assertEquals(GlyphArt.DEFAULT_ATLAS, GlyphArt.find(Glyph.GRAPH, images::get).texture(), "an empty cell of the last old row");
        assertEquals(GlyphArt.DEFAULT_ATLAS, GlyphArt.find(Glyph.KEY, images::get).texture(), "a row the old atlas does not have");
        assertEquals("mymod:textures/gui/glyph/x.png", GlyphArt.find(new Glyph("mymod", "x"), images::get).texture());
    }

    @Test
    void namedRejectsAnUnknownGlyph() {
        assertEquals(Glyph.SORT, Glyph.named("sort"));
        assertThrows(IllegalArgumentException.class, () -> Glyph.named("no_such_glyph"));
    }
}
