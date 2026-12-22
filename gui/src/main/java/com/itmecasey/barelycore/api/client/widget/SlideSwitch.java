package com.itmecasey.barelycore.api.client.widget;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.Panels;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import com.itmecasey.barelycore.internal.ThemeArt;
import java.util.function.BooleanSupplier;
import net.minecraft.network.chat.Component;

/** An on or off switch: a square knob that sits left when off and right when on. */
public class SlideSwitch extends LabeledToggle {
    public static final int WIDTH = 22;
    private static final int KNOB = 8;

    public SlideSwitch(int x, int y, BooleanSupplier on, Runnable press, Component name) {
        super(x, y, WIDTH, on, press, name);
    }

    @Override
    protected void drawControl(Canvas canvas, int x, int y, boolean on, boolean hovered) {
        if (!ThemeArt.control(canvas, "switch", x, y, WIDTH, HEIGHT, hovered, false)) {
            Panels.button(canvas, x, y, WIDTH, HEIGHT, hovered, false);
        }
        int left = on ? x + WIDTH - 2 - KNOB : x + 2;
        if (!ThemeArt.draw(canvas, left, y + 2, KNOB, KNOB, on ? "knob" : "knob_off", "knob")) {
            canvas.fill(left, y + 2, left + KNOB, y + 2 + KNOB, canvas.color(on ? Color.ACCENT : Color.TEXT_MUTED));
        }
    }
}
