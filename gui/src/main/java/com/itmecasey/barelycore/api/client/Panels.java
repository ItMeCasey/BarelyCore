package com.itmecasey.barelycore.api.client;

import com.itmecasey.barelycore.api.theme.Theme.Color;

/** Flat drawing in the theme's colors: square panels without outlines, and buttons with a one pixel border. */
public final class Panels {
    public static final int SLOT = 18;
    /** Height of the highlight bar along the top of a panel. */
    public static final int BAR = 2;

    private Panels() {
    }

    /** A screen panel: a plain fill with the highlight bar on top. */
    public static void panel(Canvas canvas, int x, int y, int width, int height) {
        canvas.fill(x, y, x + width, y + height, canvas.color(Color.PANEL));
        canvas.fill(x, y, x + width, y + BAR, canvas.color(Color.ACCENT));
    }

    /** A neutral button face; a selected one has an accent border. */
    public static void button(Canvas canvas, int x, int y, int width, int height, boolean hovered, boolean selected) {
        face(canvas, x, y, width, height, canvas.color(Color.BUTTON), hovered, selected);
    }

    /** A button face in any color. */
    public static void face(Canvas canvas, int x, int y, int width, int height, int color, boolean hovered,
                            boolean selected) {
        canvas.fill(x + 1, y + 1, x + width - 1, y + height - 1, color);
        if (hovered) {
            canvas.fill(x + 1, y + 1, x + width - 1, y + height - 1, canvas.color(Color.HOVER));
        }
        canvas.outline(x, y, width, height, canvas.color(selected ? Color.ACCENT : Color.BORDER));
    }

    /** A slot: a flat square inside an 18 pixel cell, so neighbors keep a gap. */
    public static void slot(Canvas canvas, int x, int y) {
        canvas.fill(x + 1, y + 1, x + SLOT - 1, y + SLOT - 1, canvas.color(Color.SLOT));
    }
}
