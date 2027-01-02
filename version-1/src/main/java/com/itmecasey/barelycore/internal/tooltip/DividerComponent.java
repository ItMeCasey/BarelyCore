package com.itmecasey.barelycore.internal.tooltip;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.world.inventory.tooltip.TooltipComponent;

/** Thin horizontal divider rendered between the item header and body lines. */
public final class DividerComponent implements ClientTooltipComponent, TooltipComponent {
    private static final int HEIGHT = 3;
    private final int color;
    private final int width;

    public DividerComponent(int color, int width) {
        this.color = color;
        this.width = Math.max(0, width);
    }

    @Override
    public int getHeight() {
        return HEIGHT;
    }

    @Override
    public int getWidth(Font font) {
        return width;
    }

    @Override
    public void renderImage(Font font, int x, int y, GuiGraphics graphics) {
        if (width > 0) {
            int lineY = y + 1;
            graphics.fill(x, lineY, x + width, lineY + 1, color);
        }
    }
}
