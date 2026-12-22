package com.itmecasey.barelycore.api.client;

import com.itmecasey.barelycore.api.gui.Glyph;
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
public class TextField extends EditBox {
    private static final int HEIGHT = 14;
    private static final int ICON_INSET = 15;
    private final int frameWidth;
    private final Glyph icon;

    public TextField(int x, int y, int width, Component name, Consumer<String> changed) {
        this(x, y, width, null, name, changed);
    }

    /** With an icon in front of the text, or null for none. */
    TextField(int x, int y, int width, Glyph icon, Component name, Consumer<String> changed) {
        super(Minecraft.getInstance().font, x + (icon == null ? 5 : ICON_INSET), y + 3, width - 5 - (icon == null ? 5 : ICON_INSET), HEIGHT - 4, name);
        this.frameWidth = width;
        this.icon = icon;
        setBordered(false);
        setResponder(changed);
    }

    @Override
    public void renderWidget(com.mojang.blaze3d.vertex.PoseStack pose, int mouseX, int mouseY, float partialTick) {
        renderWidget(new GuiGraphics(pose), mouseX, mouseY, partialTick);
    }

    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        Canvas canvas = Canvas.of(graphics);
        int left = getX() - (icon == null ? 5 : ICON_INSET);
        int top = getY() - 3;
        Panels.field(canvas, left, top, frameWidth, HEIGHT);
        if (isFocused()) {
            canvas.fill(left, top, left + frameWidth, top + 1, canvas.color(Color.ACCENT));
        }
        if (icon != null) {
            canvas.glyph(icon, left + 4, top + 3, canvas.color(Color.TEXT_MUTED));
        }
        setTextColor(canvas.color(Color.TEXT));
        super.renderWidget(graphics.pose(), mouseX, mouseY, partialTick);
    }
}
