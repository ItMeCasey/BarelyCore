package com.itmecasey.barelycore.api.client.widget;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.CoreButton;
import com.itmecasey.barelycore.api.client.Panels;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import net.minecraft.network.chat.Component;

/** A button with a word on it. */
public class TextButton extends CoreButton {
    public static final int HEIGHT = 12;

    private final Runnable press;

    public TextButton(int x, int y, int width, Component name, Runnable press) {
        super(x, y, width, HEIGHT, name);
        this.press = press;
    }

    @Override
    protected void press() {
        press.run();
    }

    @Override
    protected void draw(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        Panels.button(canvas, getX(), getY(), width, height, isHovered(), false);
        canvas.text(getMessage(), getX() + (width - canvas.textWidth(getMessage()) + 1) / 2, getY() + 2,
                canvas.color(Color.TEXT));
    }
}
