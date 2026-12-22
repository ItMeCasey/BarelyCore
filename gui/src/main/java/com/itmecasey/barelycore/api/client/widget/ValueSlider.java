package com.itmecasey.barelycore.api.client.widget;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.CoreWidget;
import com.itmecasey.barelycore.api.client.MouseKey;
import com.itmecasey.barelycore.api.client.Panels;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import com.itmecasey.barelycore.internal.ThemeArt;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import net.minecraft.network.chat.Component;

/** Drag, click or scroll to set a whole number; the number is written after the track. */
public class ValueSlider extends CoreWidget {
    public static final int HEIGHT = 12;
    private static final int KNOB = 8;
    private static final int TEXT_ROOM = 26;

    private final int min;
    private final int max;
    private final IntSupplier value;
    private final IntConsumer set;
    private boolean dragging;

    public ValueSlider(int x, int y, int width, int min, int max, IntSupplier value, IntConsumer set, Component name) {
        super(x, y, width, HEIGHT, name);
        this.min = min;
        this.max = Math.max(min + 1, max);
        this.value = value;
        this.set = set;
    }

    private int track() {
        return width - TEXT_ROOM;
    }

    private void choose(int wanted) {
        int now = Math.max(min, Math.min(max, wanted));
        if (now != value.getAsInt()) {
            set.accept(now);
        }
    }

    @Override
    protected void draw(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        int x = getX();
        int y = getY();
        int now = Math.max(min, Math.min(max, value.getAsInt()));
        if (!ThemeArt.control(canvas, "slider", x, y, track(), HEIGHT, isHovered(), false)) {
            Panels.button(canvas, x, y, track(), HEIGHT, isHovered(), false);
        }
        int travel = track() - 4 - KNOB;
        int knob = x + 2 + (int) Math.round((double) (now - min) / (max - min) * travel);
        int inside = track() - 4;
        if (!ThemeArt.piece(canvas, "bar", x + 2, y + 4, inside, 4, 0, 0, inside, 4)
                || !ThemeArt.piece(canvas, "bar_fill", x + 2, y + 4, inside, 4, 0, 0, knob - x - 2, 4)) {
            canvas.fill(x + 2, y + 5, knob, y + 7, canvas.color(Color.ACCENT));
            canvas.fill(knob + KNOB, y + 5, x + track() - 2, y + 7, canvas.color(Color.BORDER));
        }
        if (!ThemeArt.draw(canvas, knob, y + 2, KNOB, KNOB, "knob")) {
            canvas.fill(knob, y + 2, knob + KNOB, y + 2 + KNOB, canvas.color(Color.ACCENT));
        }
        canvas.text(Component.literal(Integer.toString(now)), x + track() + 4, y + 2, canvas.color(Color.TEXT));
    }

    @Override
    protected boolean click(double x, double y, MouseKey key) {
        if (key != MouseKey.LEFT || x >= getX() + track()) {
            return false;
        }
        dragging = true;
        drag(x, y);
        return true;
    }

    @Override
    protected void drag(double x, double y) {
        if (dragging) {
            int travel = track() - 4 - KNOB;
            double part = (x - getX() - 2 - KNOB / 2.0) / travel;
            choose(min + (int) Math.round(part * (max - min)));
        }
    }

    @Override
    protected void release() {
        dragging = false;
    }

    @Override
    protected boolean scroll(double amount) {
        if (!active) {
            return false;
        }
        choose(value.getAsInt() + (int) Math.signum(amount));
        return true;
    }
}
