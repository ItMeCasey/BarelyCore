package com.itmecasey.barelycore.api.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** A vanilla widget written against {@link Canvas}, so its source is the same on every version. */
public abstract class CoreWidget extends AbstractWidget {
    protected CoreWidget(int x, int y, int width, int height, Component name) {
        super(x, y, width, height, name);
    }

    protected abstract void draw(Canvas canvas, int mouseX, int mouseY, float partialTick);

    /** A click inside the widget; return whether it was used. */
    protected boolean click(double x, double y, MouseKey key) {
        return false;
    }

    /** The pointer moved with the button held after {@link #click} used it. */
    protected void drag(double x, double y) {
    }

    /** The button held since a click was let go. */
    protected void release() {
    }

    /** The wheel over the widget; positive is up. Return whether it was used. */
    protected boolean scroll(double amount) {
        return false;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        drag(event.x(), event.y());
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        release();
        return false;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        return visible && isMouseOver(x, y) && scroll(scrollY);
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        draw(Canvas.of(graphics), mouseX, mouseY, partialTick);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        return isActive() && isMouseOver(event.x(), event.y()) && click(event.x(), event.y(), MouseKeys.of(event.button()));
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
