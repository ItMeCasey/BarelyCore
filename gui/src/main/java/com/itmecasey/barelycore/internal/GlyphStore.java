package com.itmecasey.barelycore.internal;

import com.itmecasey.barelycore.api.gui.Glyph;
import com.itmecasey.barelycore.internal.theme.GlyphArt;
import com.itmecasey.barelycore.internal.theme.ThemeImage;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/** Remembers where each glyph's picture is until resource packs load again. */
public final class GlyphStore {
    private static final Map<Glyph, GlyphArt> FOUND = new HashMap<>();
    private static ThemeImage atlas;

    private GlyphStore() {
    }

    public static GlyphArt art(Glyph glyph) {
        return FOUND.computeIfAbsent(glyph, key -> GlyphArt.find(key, GlyphStore::image));
    }

    static void clear() {
        FOUND.clear();
        atlas = null;
    }

    private static ThemeImage image(String texture) {
        boolean shared = texture.equals(GlyphArt.ATLAS);
        if (shared && atlas != null) {
            return atlas;
        }
        try {
            ThemeImage image = Canvases.image(texture);
            if (shared) {
                atlas = image;
            }
            return image;
        } catch (IOException missing) {
            return null;
        }
    }
}
