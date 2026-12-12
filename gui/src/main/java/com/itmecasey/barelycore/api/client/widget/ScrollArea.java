package com.itmecasey.barelycore.api.client.widget;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.CoreWidget;
import com.itmecasey.barelycore.api.client.MouseKey;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import net.minecraft.network.chat.Component;

/** A window onto content taller than it, which the content draws for itself. */
public class ScrollArea extends CoreWidget {
    /** What is inside. Coordinates of clicks are from the content's own top left corner. */
    public interface Content {
        int height();

        /** Draws at {@code x}, {@code y}, {@code width} wide; anything outside the window is clipped. */
        void draw(Canvas canvas, int x, int y, int width, int mouseX, int mouseY);

        default boolean click(double x, double y, MouseKey key) {
            return false;
        }
    }

    private static final int PAD = 2;

    private final Content content;
    private final Scroller scroller;
    private boolean dragging;

    public ScrollArea(int x, int y, int width, int height, Content content, Component name) {
        super(x, y, width, height, name);
        this.content = content;
        this.scroller = new Scroller(content::height, height - 2 * PAD, 10);
    }

    public int scrolled() {
        return scroller.value();
    }

    private int barLeft() {
        return getX() + width - 1 - Scroller.WIDTH;
    }

    private int inner() {
        return width - Scroller.WIDTH - 1 - 2 * PAD;
    }

    @Override
    protected void draw(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        int x = getX();
        int y = getY();
        canvas.fill(x, y, x + width, y + height, canvas.color(Color.SLOT));
        boolean over = isMouseOver(mouseX, mouseY) && mouseX < barLeft();
        canvas.enableScissor(x + 1, y + 1, barLeft(), y + height - 1);
        content.draw(canvas, x + PAD, y + PAD - scroller.value(), inner(), over ? mouseX : -1000,
                over ? mouseY : -1000);
        canvas.disableScissor();
        scroller.draw(canvas, barLeft(), y + 1, height - 2);
    }

    @Override
    protected boolean click(double x, double y, MouseKey key) {
        if (x >= barLeft()) {
            if (key != MouseKey.LEFT) {
                return false;
            }
            dragging = true;
            scroller.grab(y, getY() + 1, height - 2);
            return true;
        }
        return content.click(x - getX() - PAD, y - getY() - PAD + scroller.value(), key);
    }

    @Override
    protected void drag(double x, double y) {
        if (dragging) {
            scroller.drag(y, getY() + 1, height - 2);
        }
    }

    @Override
    protected void release() {
        dragging = false;
        scroller.release();
    }

    @Override
    protected boolean scroll(double amount) {
        scroller.wheel(amount);
        return true;
    }
}
