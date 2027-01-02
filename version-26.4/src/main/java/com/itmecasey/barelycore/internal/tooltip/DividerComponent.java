package com.itmecasey.barelycore.internal.tooltip;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.world.inventory.tooltip.TooltipComponent;

/** Thin horizontal divider that automatically stretches to the final tooltip box width. */
public final class DividerComponent implements ClientTooltipComponent, TooltipComponent {
    private static final int HEIGHT = 3;
    private final int color;

    public DividerComponent(int color) {
        this.color = color;
    }

    @Override
    public int getHeight(Font font) {
        return HEIGHT;
    }

    @Override
    public int getWidth(Font font) {
        return 0;
    }

    @Override
    public void extractImage(Font font, int x, int y, int width, int height, GuiGraphicsExtractor graphics) {
        if (width > 0) {
            int lineY = y + 1;
            graphics.fill(x, lineY, x + width, lineY + 1, color);
        }
    }
}
