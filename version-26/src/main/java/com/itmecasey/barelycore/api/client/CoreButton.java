package com.itmecasey.barelycore.api.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;

/** A vanilla button (sound, keyboard, narration) drawn through {@link Canvas}. */
public abstract class CoreButton extends AbstractButton {
    protected CoreButton(int x, int y, int width, int height, Component name) {
        super(x, y, width, height, name);
    }

    protected abstract void press();

    protected abstract void draw(Canvas canvas, int mouseX, int mouseY, float partialTick);

    @Override
    public void onPress(InputWithModifiers input) {
        press();
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        draw(Canvas.of(graphics), mouseX, mouseY, partialTick);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
