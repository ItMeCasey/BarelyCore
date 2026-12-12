package com.itmecasey.barelycore.internal;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** This version's way of drawing a screen with a panel behind its widgets. */
public abstract class PlainScreenBase extends Screen {
    protected PlainScreenBase(Component title) {
        super(title);
    }

    protected abstract void drawPanel(GuiGraphics graphics, int mouseX, int mouseY, float partialTick);

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        drawPanel(graphics, mouseX, mouseY, partialTick);
    }

    /** The wheel over a widget; positive is up. Return whether it was used. */
    protected abstract boolean wheelOnWidget(double x, double y, double amount);

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        return wheelOnWidget(x, y, scrollY) || super.mouseScrolled(x, y, scrollX, scrollY);
    }
}
