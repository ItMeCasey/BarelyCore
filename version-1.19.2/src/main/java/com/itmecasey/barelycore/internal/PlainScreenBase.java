package com.itmecasey.barelycore.internal;

import com.itmecasey.barelycore.internal.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** This version's way of drawing a screen with a panel behind its widgets. */
public abstract class PlainScreenBase extends Screen {
    protected PlainScreenBase(Component title) {
        super(title);
    }

    protected abstract void drawPanel(GuiGraphics graphics, int mouseX, int mouseY, float partialTick);

    @Override
    public void render(com.mojang.blaze3d.vertex.PoseStack pose, int mouseX, int mouseY, float partialTick) {
        render(new GuiGraphics(pose), mouseX, mouseY, partialTick);
    }

    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics.pose());
        drawPanel(graphics, mouseX, mouseY, partialTick);
        super.render(graphics.pose(), mouseX, mouseY, partialTick);
        drawTooltips(graphics.pose(), mouseX, mouseY);
    }

    /** The wheel over a widget; positive is up. Return whether it was used. */
    protected abstract boolean wheelOnWidget(double x, double y, double amount);

    @Override
    public boolean mouseScrolled(double x, double y, double delta) {
        return wheelOnWidget(x, y, delta) || super.mouseScrolled(x, y, delta);
    }

    private void drawTooltips(com.mojang.blaze3d.vertex.PoseStack pose, int mouseX, int mouseY) {
        for (var child : children()) {
            if (child instanceof Tooltipped tipped && tipped.tooltip() != null && tipped.hovering()) {
                renderTooltip(pose, tipped.tooltip().text(), mouseX, mouseY);
            }
        }
    }
}
