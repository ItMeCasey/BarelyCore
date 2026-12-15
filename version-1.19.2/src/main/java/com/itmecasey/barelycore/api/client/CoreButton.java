package com.itmecasey.barelycore.api.client;

import com.itmecasey.barelycore.internal.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

/** A vanilla button (sound, keyboard, narration) drawn through {@link Canvas}. */
public abstract class CoreButton extends AbstractButton implements com.itmecasey.barelycore.internal.LayoutElement, com.itmecasey.barelycore.internal.Tooltipped {
    private com.itmecasey.barelycore.internal.Tooltip tooltip;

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

    public void setTooltip(com.itmecasey.barelycore.internal.Tooltip value) {
        tooltip = value;
    }

    @Override
    public com.itmecasey.barelycore.internal.Tooltip tooltip() {
        return tooltip;
    }

    @Override
    public boolean hovering() {
        return visible && isHovered;
    }

    public boolean isHovered() {
        return isHovered;
    }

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
    public void renderButton(com.mojang.blaze3d.vertex.PoseStack pose, int mouseX, int mouseY, float partialTick) {
        renderWidget(new GuiGraphics(pose), mouseX, mouseY, partialTick);
    }

    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        Canvas canvas = Canvas.of(graphics);
        draw(canvas, mouseX, mouseY, partialTick);
        canvas.finish();
    }

    @Override
    public void updateNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
