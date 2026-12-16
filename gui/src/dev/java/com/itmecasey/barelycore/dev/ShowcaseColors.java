package com.itmecasey.barelycore.dev;

import com.itmecasey.barelycore.api.client.widget.ColorWheel;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Development-only page with the color wheel. */
final class ShowcaseColors extends ShowcaseBase {
    int color = 0x3FA9E0;
    int picks;
    ColorWheel wheel;

    ShowcaseColors(Inventory inventory) {
        super(new ShowcaseScreen.EmptyMenu(), inventory, Component.literal("Barely Core"), 134, 130);
    }

    @Override
    protected void initWidgets() {
        wheel = addRenderableWidget(new ColorWheel(panelLeft() + 20, panelTop() + 22, 80, () -> color, v -> {
            color = v;
            picks++;
        }, Component.literal("Color")));
    }
}
