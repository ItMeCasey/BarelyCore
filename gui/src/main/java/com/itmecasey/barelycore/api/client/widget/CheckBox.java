package com.itmecasey.barelycore.api.client.widget;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.Panels;
import com.itmecasey.barelycore.api.gui.Glyph;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import com.itmecasey.barelycore.internal.ThemeArt;
import java.util.function.BooleanSupplier;
import net.minecraft.network.chat.Component;

/** A square box that shows a check mark when on. */
public class CheckBox extends LabeledToggle {
    public CheckBox(int x, int y, BooleanSupplier on, Runnable press, Component name) {
        super(x, y, HEIGHT, on, press, name);
    }

    @Override
    protected void drawControl(Canvas canvas, int x, int y, boolean on, boolean hovered) {
        if (!ThemeArt.control(canvas, "checkbox", x, y, HEIGHT, HEIGHT, hovered, false)) {
            Panels.button(canvas, x, y, HEIGHT, HEIGHT, hovered, false);
        }
        if (on && !ThemeArt.draw(canvas, x, y, HEIGHT, HEIGHT, "check")) {
            canvas.glyphIn(Glyph.FILTER_WHITELIST, x, y, HEIGHT, HEIGHT, canvas.color(Color.ACCENT));
        }
    }
}
