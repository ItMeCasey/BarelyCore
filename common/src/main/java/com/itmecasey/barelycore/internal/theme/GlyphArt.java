package com.itmecasey.barelycore.internal.theme;

import com.itmecasey.barelycore.api.gui.Glyph;
import java.util.function.Function;

/**
 * Where a glyph's picture is: a square of a texture, in that texture's own pixels. A picture of its own at
 * {@code textures/gui/glyph/<name>.png} comes first, then the atlas, then Core's own copy of the atlas for icons that a
 * resource pack's older or smaller atlas does not have.
 */
public record GlyphArt(String texture, int u, int v, int width, int height, int textureWidth, int textureHeight) {
    public static final String ATLAS = "barelycore:textures/gui/glyphs.png";
    public static final String DEFAULT_ATLAS = "barelycore:textures/gui/glyphs_default.png";

    /** {@code images} gives a texture's pixels, or null when no pack or mod has it. */
    public static GlyphArt find(Glyph glyph, Function<String, ThemeImage> images) {
        String own = glyph.namespace() + ":textures/gui/glyph/" + glyph.name() + ".png";
        ThemeImage single = images.apply(own);
        int cell = glyph.atlasCell();
        if (single != null || cell < 0) {
            int width = single == null ? Glyph.ATLAS_CELL : single.width();
            int height = single == null ? Glyph.ATLAS_CELL : single.height();
            return new GlyphArt(own, 0, 0, width, height, width, height);
        }
        ThemeImage atlas = images.apply(ATLAS);
        if (atlas != null) {
            GlyphArt art = cell(ATLAS, atlas.width(), atlas.height(), cell);
            if (art.width > 0 && art.v + art.height <= atlas.height() && drawn(atlas, art)) {
                return art;
            }
        }
        int rows = (Glyph.ATLAS.size() + Glyph.ATLAS_COLUMNS - 1) / Glyph.ATLAS_COLUMNS;
        return cell(DEFAULT_ATLAS, Glyph.ATLAS_COLUMNS * Glyph.ATLAS_CELL, rows * Glyph.ATLAS_CELL, cell);
    }

    private static GlyphArt cell(String texture, int width, int height, int cell) {
        int side = width / Glyph.ATLAS_COLUMNS;
        return new GlyphArt(texture, cell % Glyph.ATLAS_COLUMNS * side, cell / Glyph.ATLAS_COLUMNS * side, side, side,
                width, height);
    }

    private static boolean drawn(ThemeImage image, GlyphArt art) {
        for (int y = art.v; y < art.v + art.height; y++) {
            for (int x = art.u; x < art.u + art.width; x++) {
                if (image.pixels()[y * image.width() + x] >>> 24 != 0) {
                    return true;
                }
            }
        }
        return false;
    }
}
