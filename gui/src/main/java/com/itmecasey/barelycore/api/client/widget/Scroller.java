package com.itmecasey.barelycore.api.client.widget;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.gui.GuiMath;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import com.itmecasey.barelycore.internal.ThemeArt;
import java.util.function.IntSupplier;

/**
 * How far something is scrolled, and its bar. The unit is whatever the owner counts in (pixels, rows): {@code view}
 * units show out of {@code content}, and a notch of the wheel moves {@code step}.
 */
public final class Scroller {
    public static final int WIDTH = 4;

    private final IntSupplier content;
    private final int view;
    private final int step;
    private int value;
    private boolean dragging;

    public Scroller(IntSupplier content, int view, int step) {
        this.content = content;
        this.view = view;
        this.step = step;
    }

    public int overflow() {
        return Math.max(0, content.getAsInt() - view);
    }

    /** Where it is scrolled to, kept in range as the content changes. */
    public int value() {
        to(value);
        return value;
    }

    public void to(int wanted) {
        value = Math.max(0, Math.min(overflow(), wanted));
    }

    public void wheel(double amount) {
        to(value - (int) Math.round(amount * step));
    }

    /** Draws the track and thumb; nothing when everything fits. */
    public void draw(Canvas canvas, int x, int y, int height) {
        if (overflow() == 0) {
            return;
        }
        int thumb = GuiMath.thumbSize(height, view, content.getAsInt());
        int top = y + (height - thumb) * value() / overflow();
        if (!ThemeArt.draw(canvas, x, y, WIDTH, height, "scroll_track")) {
            canvas.fill(x, y, x + WIDTH, y + height, canvas.color(Color.TRACK));
        }
        if (!ThemeArt.draw(canvas, x, top, WIDTH, thumb, dragging ? "scroll_thumb_selected" : "scroll_thumb",
                "scroll_thumb")) {
            canvas.fill(x, top, x + WIDTH, top + thumb, canvas.color(dragging ? Color.ACCENT : Color.TEXT_MUTED));
        }
    }

    /** Starts dragging the thumb to the pointer; {@code y} and {@code height} are the bar's. */
    public void grab(double pointer, int y, int height) {
        dragging = true;
        drag(pointer, y, height);
    }

    public void drag(double pointer, int y, int height) {
        int thumb = GuiMath.thumbSize(height, view, content.getAsInt());
        int travel = height - thumb;
        if (dragging && travel > 0) {
            to((int) Math.round((pointer - y - thumb / 2.0) * overflow() / travel));
        }
    }

    public void release() {
        dragging = false;
    }
}
