package com.itmecasey.barelycore.internal;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

/** One of Minecraft's own buttons, 20 high; how they are made differs between versions. */
final class VanillaButtons {
    private VanillaButtons() {}

    static AbstractWidget button(Component name, int x, int y, int width, Runnable press) {
        return new Button(x, y, width, 20, name, button -> press.run());
    }
}
