package com.itmecasey.barelycore.internal;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** The button for {@link AppearanceScreen} on Minecraft's Video Settings screen; each loader adds it after the screen is built. */
public final class AppearanceEntry {
    private static final int MARGIN = 6;
    private static final int WIDEST = 100;

    private AppearanceEntry() {
    }

    /** The button to add to this screen, or null if it is not the Video Settings screen. It sits in the top right corner. */
    public static AbstractWidget buttonFor(Screen screen) {
        if (!Screens.isVideoSettings(screen)) {
            return null;
        }
        Minecraft minecraft = Minecraft.getInstance();
        int titleRight = (screen.width + minecraft.font.width(screen.getTitle())) / 2;
        int width = Math.min(WIDEST, screen.width - titleRight - 2 * MARGIN);
        return Screens.button(Component.translatable("gui.barelycore.appearance"), screen.width - MARGIN - width,
                MARGIN, width, () -> Screens.open(new AppearanceScreen(screen)));
    }
}
