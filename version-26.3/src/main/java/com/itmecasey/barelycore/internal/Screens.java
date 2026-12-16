package com.itmecasey.barelycore.internal;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** Opens a screen; the call moved between Minecraft versions. */
public final class Screens {
    private Screens() {}

    /** Whether this is Minecraft's own Video Settings screen. */
    public static boolean isVideoSettings(Screen screen) {
        return screen instanceof net.minecraft.client.gui.screens.options.VideoSettingsScreen;
    }

    /** One of Minecraft's own buttons, 20 high. */
    public static net.minecraft.client.gui.components.AbstractWidget button(net.minecraft.network.chat.Component name,
            int x, int y, int width, Runnable press) {
        return net.minecraft.client.gui.components.Button.builder(name, button -> press.run())
                .bounds(x, y, width, 20).build();
    }

    public static void open(Screen screen) {
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.gui.setScreen(screen);
    }
}
