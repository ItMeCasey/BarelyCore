package com.itmecasey.barelycore.api.client.widget;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.CoreButton;
import com.itmecasey.barelycore.api.client.Panels;
import com.itmecasey.barelycore.api.client.Themes;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import net.minecraft.client.gui.components.Tooltip;

/** Cycles the player's theme. It shows the theme's panel and text colors and is named after the theme. */
public class ThemeButton extends CoreButton {
    public ThemeButton(int x, int y, int size) {
        super(x, y, size, size, Themes.name(Themes.current()));
        setTooltip(Tooltip.create(getMessage()));
    }

    @Override
    protected void press() {
        Themes.cycle();
        setMessage(Themes.name(Themes.current()));
        setTooltip(Tooltip.create(getMessage()));
    }

    @Override
    protected void draw(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        int x = getX();
        int y = getY();
        Panels.raised(canvas, x, y, width, height);
        canvas.fill(x + 3, y + 3, x + width - 3, y + height / 2, canvas.color(Color.PANEL_LIGHT));
        canvas.fill(x + 3, y + height / 2, x + width - 3, y + height - 3, canvas.color(Color.TEXT));
        if (isHovered()) {
            canvas.fill(x + 2, y + 2, x + width - 2, y + height - 2, canvas.color(Color.HOVER));
        }
    }
}
