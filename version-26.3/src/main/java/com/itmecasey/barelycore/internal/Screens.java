package com.itmecasey.barelycore.internal;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** Opens a screen; the call moved between Minecraft versions. */
public final class Screens {
    private Screens() {}

    public static void open(Screen screen) {
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.gui.setScreen(screen);
    }
}
