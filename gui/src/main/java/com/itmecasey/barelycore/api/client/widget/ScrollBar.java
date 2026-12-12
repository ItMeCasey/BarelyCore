package com.itmecasey.barelycore.api.client.widget;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.CoreWidget;
import com.itmecasey.barelycore.api.client.MouseKey;
import net.minecraft.network.chat.Component;

/** A scroll bar on its own, for content the screen draws itself. */
public class ScrollBar extends CoreWidget {
    private final Scroller scroller;

    public ScrollBar(int x, int y, int height, Scroller scroller) {
        super(x, y, Scroller.WIDTH, height, Component.translatable("gui.barelycore.scroll"));
        this.scroller = scroller;
    }

    @Override
    protected void draw(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        scroller.draw(canvas, getX(), getY(), height);
    }

    @Override
    protected boolean click(double x, double y, MouseKey key) {
        if (key != MouseKey.LEFT) {
            return false;
        }
        scroller.grab(y, getY(), height);
        return true;
    }

    @Override
    protected void drag(double x, double y) {
        scroller.drag(y, getY(), height);
    }

    @Override
    protected void release() {
        scroller.release();
    }

    @Override
    protected boolean scroll(double amount) {
        scroller.wheel(amount);
        return true;
    }
}
