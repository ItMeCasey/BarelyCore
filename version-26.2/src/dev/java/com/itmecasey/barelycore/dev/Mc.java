package com.itmecasey.barelycore.dev;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.Screen;

/** The client calls the tour needs that moved between 26.x versions. */
final class Mc {
    private Mc() {
    }

    static boolean loadingOverlay(Minecraft minecraft) {
        return minecraft.gui.overlay() != null;
    }

    static Screen screen(Minecraft minecraft) {
        return minecraft.gui.screen();
    }

    static void setScreen(Minecraft minecraft, Screen screen) {
        minecraft.gui.setScreen(screen);
    }

    static void screenshot(Minecraft minecraft, String file, Runnable saved) {
        Screenshot.grab(minecraft.gameDirectory, file, minecraft.gameRenderer.mainRenderTarget(), 1, message -> saved.run());
    }
}
