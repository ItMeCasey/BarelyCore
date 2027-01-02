package com.itmecasey.barelycore.internal.tooltip;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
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
    public int getHeight() {
        return HEIGHT;
    }

    @Override
    public int getWidth(Font font) {
        return ICON_SIZE + GAP + font.width(title);
    }

    @Override
    public void renderText(Font font, int x, int y, org.joml.Matrix4f matrix, net.minecraft.client.renderer.MultiBufferSource.BufferSource buffer) {
        font.drawInBatch(title, x + ICON_SIZE + GAP, y + (ICON_SIZE - font.lineHeight) / 2F, color, shadow, matrix, buffer, Font.DisplayMode.NORMAL, 0, 0xF000F0);
    }

    @Override
    public void renderImage(Font font, int x, int y, GuiGraphics graphics) {
        graphics.renderFakeItem(stack, x, y);
    }
}
