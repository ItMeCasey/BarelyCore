package com.itmecasey.barelycore.api.client.widget;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.CoreWidget;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import net.minecraft.network.chat.Component;

/** The name of a group, with a line running on to the right. */
public class SectionHeader extends CoreWidget {
    public static final int HEIGHT = 9;

    public SectionHeader(int x, int y, int width, Component name) {
        super(x, y, width, HEIGHT, name);
        active = false;
    }

    @Override
    protected void draw(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        canvas.text(getMessage(), getX(), getY(), canvas.color(Color.TEXT_MUTED));
        int line = getX() + canvas.textWidth(getMessage()) + 4;
        if (line < getX() + width) {
            canvas.fill(line, getY() + 4, getX() + width, getY() + 5, canvas.color(Color.BORDER));
        }
    }
}
