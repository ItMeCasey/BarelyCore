package com.itmecasey.barelycore.api.client.widget;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.CoreWidget;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import net.minecraft.network.chat.Component;

/** A thin line between groups. */
public class Divider extends CoreWidget {
    public Divider(int x, int y, int width) {
        super(x, y, width, 1, Component.empty());
        active = false;
    }

    @Override
    protected void draw(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        canvas.fill(getX(), getY(), getX() + width, getY() + 1, canvas.color(Color.BORDER));
    }
}
