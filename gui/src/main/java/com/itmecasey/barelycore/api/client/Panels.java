package com.itmecasey.barelycore.api.client;

import com.itmecasey.barelycore.api.gui.GuiMath;
import com.itmecasey.barelycore.api.theme.Theme.Color;

/** Plain-fill drawing in the theme's colors: raised panels, sunken slot frames and beveled color boxes. */
public final class Panels {
    public static final int SLOT = 18;

    private Panels() {
    }

    /** A raised panel with an outline. */
    public static void raised(Canvas canvas, int x, int y, int width, int height) {
        int right = x + width;
        int bottom = y + height;
        canvas.fill(x, y, right, bottom, canvas.color(Color.EDGE));
        canvas.fill(x + 1, y + 1, right - 1, bottom - 1, canvas.color(Color.PANEL_LIGHT));
        canvas.fill(x + 2, y + 2, right - 1, bottom - 1, canvas.color(Color.PANEL_SHADOW));
        canvas.fill(x + 2, y + 2, right - 2, bottom - 2, canvas.color(Color.PANEL));
    }

    /** The 18 pixel frame around a slot. */
    public static void slot(Canvas canvas, int x, int y) {
        sunken(canvas, x, y, SLOT, SLOT, canvas.color(Color.SLOT));
    }

    /** A sunken frame of any size, filled with {@code face}. */
    public static void sunken(Canvas canvas, int x, int y, int width, int height, int face) {
        canvas.fill(x, y, x + width, y + height, canvas.color(Color.SLOT_SHADOW));
        canvas.fill(x + 1, y + 1, x + width, y + height, canvas.color(Color.SLOT_LIGHT));
        canvas.fill(x + 1, y + 1, x + width - 1, y + height - 1, face);
    }

    /** A solid colored square with a black edge, a lighter top and left and a darker bottom and right. */
    public static void bevelBox(Canvas canvas, int x, int y, int size, int base) {
        canvas.fill(x, y, x + size, y + size, canvas.color(Color.EDGE));
        canvas.fill(x + 1, y + 1, x + size - 1, y + size - 1, GuiMath.shade(base, 1.2));
        canvas.fill(x + 2, y + 2, x + size - 1, y + size - 1, GuiMath.shade(base, 0.72));
        canvas.fill(x + 2, y + 2, x + size - 2, y + size - 2, base);
    }
}
