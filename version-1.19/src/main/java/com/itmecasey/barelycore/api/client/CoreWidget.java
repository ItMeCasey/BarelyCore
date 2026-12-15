package com.itmecasey.barelycore.api.client;

import com.itmecasey.barelycore.internal.WidgetBase;
import com.itmecasey.barelycore.internal.GuiGraphics;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

/** A vanilla widget written against {@link Canvas}, so its source is the same on every version. */
public abstract class CoreWidget extends WidgetBase {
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
    @Override
    protected boolean scroll(double amount) {
        return false;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        drag(mouseX, mouseY);
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        release();
        return false;
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        Canvas canvas = Canvas.of(graphics);
        draw(canvas, mouseX, mouseY, partialTick);
        canvas.finish();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        return active && visible && isMouseOver(mouseX, mouseY) && click(mouseX, mouseY, MouseKeys.of(button));
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
