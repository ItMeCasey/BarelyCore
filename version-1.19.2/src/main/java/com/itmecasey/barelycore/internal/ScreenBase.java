package com.itmecasey.barelycore.internal;

import com.itmecasey.barelycore.internal.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;

/** This version's way of drawing a container screen with its background. */
public abstract class ScreenBase<M extends AbstractContainerMenu> extends AbstractContainerScreen<M> {
    protected ScreenBase(M menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    protected void renderContents(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics.pose());
        super.render(graphics.pose(), mouseX, mouseY, partialTick);
        drawTooltips(graphics.pose(), mouseX, mouseY);
    }

    @Override
    public void render(com.mojang.blaze3d.vertex.PoseStack pose, int mouseX, int mouseY, float partialTick) {
        render(new GuiGraphics(pose), mouseX, mouseY, partialTick);
    }

    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics.pose(), mouseX, mouseY, partialTick);
        drawTooltips(graphics.pose(), mouseX, mouseY);
    }

    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        renderTooltip(graphics.pose(), mouseX, mouseY);
    }

    @Override
    protected void renderBg(com.mojang.blaze3d.vertex.PoseStack pose, float partialTick, int mouseX, int mouseY) {
        renderBg(new GuiGraphics(pose), partialTick, mouseX, mouseY);
    }

    protected abstract void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY);

    @Override
    protected void renderLabels(com.mojang.blaze3d.vertex.PoseStack pose, int mouseX, int mouseY) {
        renderLabels(new GuiGraphics(pose), mouseX, mouseY);
    }

    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics.pose(), mouseX, mouseY);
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
