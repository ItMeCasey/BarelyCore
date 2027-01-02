package com.itmecasey.barelycore.internal.tooltip;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;

/** Header row component: draws a 16x16 item icon beside the item's title text inside vanilla's tooltip frame. */
public final class IconTitleComponent implements ClientTooltipComponent, TooltipComponent {
    private static final int ICON_SIZE = 16;
    private static final int GAP = 3;
    private static final int HEIGHT = 16;

    private final ItemStack stack;
    private final Component title;
    private final int color;
    private final boolean shadow;

    public IconTitleComponent(ItemStack stack, Component title, int color, boolean shadow) {
        this.stack = stack.copy();
        this.title = title;
        this.color = color;
        this.shadow = shadow;
    }

    @Override
    public int getHeight(Font font) {
        return HEIGHT;
    }

    @Override
    public int getWidth(Font font) {
        return ICON_SIZE + GAP + font.width(title);
    }

    @Override
    public void extractText(GuiGraphicsExtractor graphics, Font font, int x, int y) {
        graphics.text(font, title, x + ICON_SIZE + GAP, y + (ICON_SIZE - font.lineHeight) / 2, color, shadow);
    }

    @Override
    public void extractImage(Font font, int x, int y, int width, int height, GuiGraphicsExtractor graphics) {
        graphics.fakeItem(stack, x, y);
    }
}
