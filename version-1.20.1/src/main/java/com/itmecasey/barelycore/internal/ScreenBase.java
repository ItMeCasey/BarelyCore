package com.itmecasey.barelycore.internal;

import net.minecraft.client.gui.GuiGraphics;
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
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
    }
}
