package com.itmecasey.barelycore.dev;

import com.itmecasey.barelycore.api.client.screen.CoreContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;

/** The showcase screen's version-specific part. */
abstract class ShowcaseBase extends CoreContainerScreen<AbstractContainerMenu> {
    ShowcaseBase(AbstractContainerMenu menu, Inventory inventory, Component title, int width, int height) {
        super(menu, inventory, title, width, height);
    }

    /** Where the pointer is drawn as being, so a picture can show a tooltip; the real one when negative. */
    int hoverX = -1;
    int hoverY = -1;

    @Override
    public void extractRenderState(net.minecraft.client.gui.GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, hoverX < 0 ? mouseX : hoverX, hoverX < 0 ? mouseY : hoverY, partialTick);
    }

    /** Whether vanilla would treat a click here as outside the screen and drop the carried stack. */
    boolean outside(double x, double y) {
        return hasClickedOutside(x, y, panelLeft(), panelTop());
    }

    static net.minecraft.world.inventory.Slot slot(net.minecraft.world.Container container, int index, int x, int y) {
        return new net.minecraft.world.inventory.Slot(container, index, x, y);
    }

    /** Draws a widget that takes no input. */
    void decoration(net.minecraft.client.gui.components.AbstractWidget widget) {
        addRenderableOnly(widget);
    }
}
