package com.itmecasey.barelycore.internal;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

/** The button for {@link AppearanceScreen} on Minecraft's Video Settings screen; each loader adds it after the screen is built. */
public final class AppearanceEntry {
    private static final int MARGIN = 6;
    private static final int WIDEST = 100;

    private AppearanceEntry() {
    }

    private static boolean isVideoSettings(Screen screen) {
        return screen.getTitle().getContents() instanceof TranslatableContents title
                && title.getKey().equals("options.videoTitle");
    }

    /** The button to add to this screen, or null if it is not the Video Settings screen. It sits in the top right corner. */
    public static AbstractWidget buttonFor(Screen screen) {
        if (!isVideoSettings(screen)) {
            return null;
        }
        Minecraft minecraft = Minecraft.getInstance();
        int titleRight = (screen.width + minecraft.font.width(screen.getTitle())) / 2;
        int width = Math.min(WIDEST, screen.width - titleRight - 2 * MARGIN);
        return VanillaButtons.button(Component.translatable("gui.barelycore.appearance"), screen.width - MARGIN - width,
                MARGIN, width, () -> Screens.open(new AppearanceScreen(screen)));
    }
}
