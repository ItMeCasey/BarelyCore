package com.itmecasey.barelycore.api.client;

import com.itmecasey.barelycore.api.theme.Theme.Color;
import com.itmecasey.barelycore.internal.AppearanceStore;
import com.itmecasey.barelycore.internal.PanelTextures;
import com.itmecasey.barelycore.internal.ThemeArt;
import com.itmecasey.barelycore.internal.appearance.Appearance;

/**
 * Drawing in the theme's colors and the player's style: flat panels without outlines and buttons with a one pixel
 * border, or vanilla's beveled panels and inset slots.
 */
public final class Panels {
    public static final int SLOT = 18;
    /** Height of the highlight bar along the top of a panel. */
    public static final int BAR = 2;

    private static final int LIGHT_EDGE = 0xFFFFFFFF;
    private static final int PANEL_SHADE = 0xFF555555;
    private static final int SLOT_SHADE = 0xFF373737;

    private Panels() {
    }

    /** A screen panel: a fill with the highlight bar on top, or vanilla's rounded outlined and beveled panel. */
    public static void panel(Canvas canvas, int x, int y, int width, int height) {
        if (ThemeArt.panel(canvas, x, y, width, height)) {
            return;
        }
        Appearance look = AppearanceStore.get();
        int color = canvas.color(Color.PANEL);
        if (look.vanilla()) {
            // Clip the four outer corner pixels to match vanilla's rounded container panel silhouette.
            int panelColor = look.faded(color);
            if (look.patterned()) {
                PanelTextures.draw(canvas, look, color, x + 1, y + 1, width - 2, height - 2);
            } else {
                canvas.fill(x + 2, y + 1, x + width - 2, y + height - 1, panelColor);
                canvas.fill(x + 1, y + 2, x + 2, y + height - 2, panelColor);
                canvas.fill(x + width - 2, y + 2, x + width - 1, y + height - 2, panelColor);
            }
            int black = look.faded(0xFF000000);
            int light = look.faded(LIGHT_EDGE);
            int shade = look.faded(PANEL_SHADE);
            // Rounded 1px black outer border
            canvas.fill(x + 2, y, x + width - 2, y + 1, black);
            canvas.fill(x + 2, y + height - 1, x + width - 2, y + height, black);
            canvas.fill(x, y + 2, x + 1, y + height - 2, black);
            canvas.fill(x + width - 1, y + 2, x + width, y + height - 2, black);
            canvas.fill(x + 1, y + 1, x + 2, y + 2, black);
            canvas.fill(x + width - 2, y + 1, x + width - 1, y + 2, black);
            canvas.fill(x + 1, y + height - 2, x + 2, y + height - 1, black);
            canvas.fill(x + width - 2, y + height - 2, x + width - 1, y + height - 1, black);
            // Inner 2px bevel tucked inside the rounded border
            canvas.fill(x + 2, y + 1, x + width - 3, y + 3, light);
            canvas.fill(x + 1, y + 2, x + 3, y + height - 3, light);
            canvas.fill(x + 3, y + height - 3, x + width - 2, y + height - 1, shade);
            canvas.fill(x + width - 3, y + 3, x + width - 1, y + height - 2, shade);
        } else {
            if (look.patterned()) {
                PanelTextures.draw(canvas, look, color, x, y, width, height);
            } else {
                canvas.fill(x, y, x + width, y + height, look.faded(color));
            }
            canvas.fill(x, y, x + width, y + BAR, canvas.color(Color.ACCENT));
        }
    }

    private static void bevel(Canvas canvas, int x, int y, int width, int height, int size, int topLeft,
                              int bottomRight) {
        canvas.fill(x, y, x + width - size, y + size, topLeft);
        canvas.fill(x, y + size, x + size, y + height - size, topLeft);
        canvas.fill(x + size, y + height - size, x + width, y + height, bottomRight);
        canvas.fill(x + width - size, y + size, x + width, y + height - size, bottomRight);
    }

    /** A neutral button face; a selected one has an accent border. */
    public static void button(Canvas canvas, int x, int y, int width, int height, boolean hovered, boolean selected) {
        if (!ThemeArt.control(canvas, "button", x, y, width, height, hovered, selected)) {
            face(canvas, x, y, width, height, canvas.color(Color.BUTTON), hovered, selected);
        }
    }

    /** The sunken box behind text, a list or a gauge. */
    public static void field(Canvas canvas, int x, int y, int width, int height) {
        if (!ThemeArt.draw(canvas, x, y, width, height, "field")) {
            canvas.fill(x, y, x + width, y + height, canvas.color(Color.SLOT));
        }
    }

    /** The box of a list that opens over the screen. */
    public static void popup(Canvas canvas, int x, int y, int width, int height) {
        if (!ThemeArt.draw(canvas, x, y, width, height, "popup")) {
            canvas.fill(x, y, x + width, y + height, canvas.color(Color.BUTTON));
            canvas.outline(x, y, width, height, canvas.color(Color.BORDER));
        }
    }

    /** A button face in any color. */
    public static void face(Canvas canvas, int x, int y, int width, int height, int color, boolean hovered,
                            boolean selected) {
        if (width > 6 && height > 6 && ThemeArt.control(canvas, "button", x, y, width, height, hovered, selected)) {
            canvas.fill(x + 2, y + 2, x + width - 2, y + height - 2, color);
            if (hovered) {
                canvas.fill(x + 2, y + 2, x + width - 2, y + height - 2, canvas.color(Color.HOVER));
            }
            return;
        }
        boolean vanilla = AppearanceStore.get().vanilla();
        canvas.fill(x + 1, y + 1, x + width - 1, y + height - 1, color);
        if (vanilla) {
            bevel(canvas, x + 1, y + 1, width - 2, height - 2, 1, LIGHT_EDGE, PANEL_SHADE);
        }
        if (hovered) {
            canvas.fill(x + 1, y + 1, x + width - 1, y + height - 1, canvas.color(Color.HOVER));
        }
        canvas.outline(x, y, width, height, selected ? canvas.color(Color.ACCENT)
                : vanilla ? 0xFF000000 : canvas.color(Color.BORDER));
    }

    /** A slot: a flat square inside an 18 pixel cell, so neighbors keep a gap; inset in the vanilla style. */
    public static void slot(Canvas canvas, int x, int y) {
        if (ThemeArt.draw(canvas, x, y, SLOT, SLOT, "slot")) {
            return;
        }
        canvas.fill(x + 1, y + 1, x + SLOT - 1, y + SLOT - 1, canvas.color(Color.SLOT));
        if (AppearanceStore.get().vanilla()) {
            bevel(canvas, x, y, SLOT, SLOT, 1, SLOT_SHADE, LIGHT_EDGE);
        }
    }
}
