package com.itmecasey.barelycore.api.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

/** A vanilla button (sound, keyboard, narration) drawn through {@link Canvas}. */
public abstract class CoreButton extends AbstractButton {
    protected CoreButton(int x, int y, int width, int height, Component name) {
        super(x, y, width, height, name);
    }

    protected abstract void press();

    protected abstract void draw(Canvas canvas, int mouseX, int mouseY, float partialTick);

    @Override
    public void onPress() {
        press();
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        Canvas canvas = Canvas.of(graphics);
        draw(canvas, mouseX, mouseY, partialTick);
        canvas.finish();
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
