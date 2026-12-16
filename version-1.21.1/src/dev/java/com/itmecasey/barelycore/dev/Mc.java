package com.itmecasey.barelycore.dev;

import com.mojang.blaze3d.platform.InputConstants;
import java.io.IOException;
import java.io.UncheckedIOException;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.Screen;

/** The client calls the tour needs that differ between versions. */
final class Mc {
    private Mc() {
    }

    static boolean loadingOverlay(Minecraft minecraft) {
        return minecraft.getOverlay() != null;
    }

    static Screen screen(Minecraft minecraft) {
        return minecraft.screen;
    }

    static void setScreen(Minecraft minecraft, Screen screen) {
        minecraft.setScreen(screen);
    }

    static void screenshot(Minecraft minecraft, String file, Runnable saved) {
        Screenshot.grab(minecraft.gameDirectory, file, minecraft.getMainRenderTarget(), message -> saved.run());
    }

    static Screen videoSettings(Minecraft minecraft) {
        return new net.minecraft.client.gui.screens.options.VideoSettingsScreen(screen(minecraft), minecraft,
                minecraft.options);
    }

    static int left(net.minecraft.client.gui.components.AbstractWidget widget) {
        return widget.getX();
    }

    static int top(net.minecraft.client.gui.components.AbstractWidget widget) {
        return widget.getY();
    }

    static void createFlatWorld(Minecraft minecraft, String name) {
        LevelStorageSource source = minecraft.getLevelSource();
        if (source.levelExists(name)) {
            try (LevelStorageSource.LevelStorageAccess access = source.createAccess(name)) {
                access.deleteLevel();
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
        LevelSettings settings = new LevelSettings(name, GameType.SURVIVAL, false, Difficulty.PEACEFUL, true,
                new GameRules(), WorldDataConfiguration.DEFAULT);
        minecraft.createWorldOpenFlows().createFreshLevel(name, settings, new WorldOptions(0L, false, false),
                registries -> registries.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value()
                        .createWorldDimensions(), new TitleScreen());
    }

    static void press(Screen screen, double x, double y) {
        screen.mouseClicked(x, y, InputConstants.MOUSE_BUTTON_LEFT);
    }

    static void move(Screen screen, double x, double y) {
        screen.mouseDragged(x, y, InputConstants.MOUSE_BUTTON_LEFT, 0, 0);
    }

    static void release(Screen screen, double x, double y) {
        screen.mouseReleased(x, y, InputConstants.MOUSE_BUTTON_LEFT);
    }

    static void type(Screen screen, String text) {
        for (char c : text.toCharArray()) {
            screen.charTyped(c, 0);
        }
    }

    static void click(Screen screen, double x, double y) {
        screen.mouseClicked(x, y, InputConstants.MOUSE_BUTTON_LEFT);
    }

    static void doubleClick(Screen screen, double x, double y) {
        for (int i = 0; i < 2; i++) {
            screen.mouseClicked(x, y, InputConstants.MOUSE_BUTTON_LEFT);
            screen.mouseReleased(x, y, InputConstants.MOUSE_BUTTON_LEFT);
        }
    }

    /** Presses, drags and lets go through the screen's own handlers. */
    static void drag(Screen screen, double fromX, double fromY, double toX, double toY) {
        screen.mouseClicked(fromX, fromY, InputConstants.MOUSE_BUTTON_LEFT);
        screen.mouseDragged(toX, toY, InputConstants.MOUSE_BUTTON_LEFT, toX - fromX, toY - fromY);
        screen.mouseReleased(toX, toY, InputConstants.MOUSE_BUTTON_LEFT);
    }
}
