package com.itmecasey.barelycore.api.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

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
    void namedRejectsAnUnknownGlyph() {
        assertEquals(Glyph.SORT, Glyph.named("sort"));
        assertThrows(IllegalArgumentException.class, () -> Glyph.named("no_such_glyph"));
    }
}
