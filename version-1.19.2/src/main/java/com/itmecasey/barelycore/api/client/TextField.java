package com.itmecasey.barelycore.api.client;

import com.itmecasey.barelycore.api.theme.Theme.Color;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import com.itmecasey.barelycore.internal.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

/**
 * A text box in the theme's look. {@code x}, {@code y} and {@code width} are those of its frame. This version's edit box
 * always draws a text shadow.
 */
public class TextField extends EditBox implements com.itmecasey.barelycore.internal.LayoutElement, com.itmecasey.barelycore.internal.Tooltipped {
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

    private static final int HEIGHT = 14;
    private final int frameWidth;

    public TextField(int x, int y, int width, Component name, Consumer<String> changed) {
        super(Minecraft.getInstance().font, x + 5, y + 3, width - 10, HEIGHT - 4, name);
        this.frameWidth = width;
        setBordered(false);
        setResponder(changed);
    }

    @Override
    public void renderButton(com.mojang.blaze3d.vertex.PoseStack pose, int mouseX, int mouseY, float partialTick) {
        renderWidget(new GuiGraphics(pose), mouseX, mouseY, partialTick);
    }

    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        Canvas canvas = Canvas.of(graphics);
        int left = getX() - 5;
        int top = getY() - 3;
        canvas.fill(left, top, left + frameWidth, top + HEIGHT, canvas.color(Color.SLOT));
        if (isFocused()) {
            canvas.fill(left, top, left + frameWidth, top + 1, canvas.color(Color.ACCENT));
        }
        setTextColor(canvas.color(Color.TEXT));
        super.renderButton(graphics.pose(), mouseX, mouseY, partialTick);
    }
}
