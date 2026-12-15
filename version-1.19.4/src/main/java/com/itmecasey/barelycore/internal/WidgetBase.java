package com.itmecasey.barelycore.internal;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;

/** This version's form of the mouse wheel on a widget. */
public abstract class WidgetBase extends AbstractWidget {
    protected WidgetBase(int x, int y, int width, int height, Component name) {
        super(x, y, width, height, name);
    }

    protected abstract boolean scroll(double amount);

    protected abstract void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick);

    @Override
    public void renderWidget(com.mojang.blaze3d.vertex.PoseStack pose, int mouseX, int mouseY, float partialTick) {
        renderWidget(new GuiGraphics(pose), mouseX, mouseY, partialTick);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double delta) {
        return visible && isMouseOver(x, y) && scroll(delta);
    }

    /** The newer versions' form, so shared code can call one method. */
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        return mouseScrolled(x, y, scrollY);
    }
}
