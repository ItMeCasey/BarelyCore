package com.itmecasey.barelycore.api.client.widget;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.Panels;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import java.util.function.BooleanSupplier;
import net.minecraft.network.chat.Component;

/** One choice of a group: a square box with a filled square in it when chosen. The owner keeps the choice. */
public class RadioButton extends LabeledToggle {
    public RadioButton(int x, int y, BooleanSupplier chosen, Runnable choose, Component name) {
        super(x, y, HEIGHT, chosen, choose, name);
    }

    @Override
    protected void drawControl(Canvas canvas, int x, int y, boolean on, boolean hovered) {
        Panels.button(canvas, x, y, HEIGHT, HEIGHT, hovered, false);
        if (on) {
            canvas.fill(x + 3, y + 3, x + HEIGHT - 3, y + HEIGHT - 3, canvas.color(Color.ACCENT));
        }
    }
}
