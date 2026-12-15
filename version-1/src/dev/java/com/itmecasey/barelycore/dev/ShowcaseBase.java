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

    /** Whether vanilla would treat a click here as outside the screen and drop the carried stack. */
    boolean outside(double x, double y) {
        return hasClickedOutside(x, y, panelLeft(), panelTop(), 0);
    }

    /** Draws a widget that takes no input. */
    void decoration(net.minecraft.client.gui.components.AbstractWidget widget) {
        addRenderableOnly(widget);
    }
}
