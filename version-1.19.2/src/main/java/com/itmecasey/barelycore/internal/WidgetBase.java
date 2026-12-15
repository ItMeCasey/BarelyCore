package com.itmecasey.barelycore.internal;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

/** This version's form of a widget: fields for the position, renderButton for drawing. */
public abstract class WidgetBase extends AbstractWidget implements LayoutElement, Tooltipped {
    protected WidgetBase(int x, int y, int width, int height, Component name) {
        super(x, y, width, height, name);
    }

    private Tooltip tooltip;

    @Override
    public int getX() {
        return x;
    }

    @Override
    public int getY() {
        return y;
    }

    @Override
    public void setX(int value) {
        x = value;
    }

    @Override
    public void setY(int value) {
        y = value;
    }

    public void setTooltip(Tooltip value) {
        tooltip = value;
    }

    @Override
    public Tooltip tooltip() {
        return tooltip;
    }

    @Override
    public boolean hovering() {
        return visible && isHovered;
    }

    public boolean isHovered() {
        return isHovered;
    }

    protected abstract boolean scroll(double amount);

    protected abstract void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick);

    protected abstract void updateWidgetNarration(NarrationElementOutput output);

    @Override
    public void renderButton(com.mojang.blaze3d.vertex.PoseStack pose, int mouseX, int mouseY, float partialTick) {
        renderWidget(new GuiGraphics(pose), mouseX, mouseY, partialTick);
    }

    @Override
    public void updateNarration(NarrationElementOutput output) {
        updateWidgetNarration(output);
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
