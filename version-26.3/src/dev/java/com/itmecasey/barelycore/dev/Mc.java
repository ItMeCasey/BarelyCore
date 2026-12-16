package com.itmecasey.barelycore.dev;

import com.mojang.blaze3d.platform.InputConstants;
import java.io.IOException;
import java.io.UncheckedIOException;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.LevelStorageSource;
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
        LevelSettings settings = new LevelSettings(name, GameType.SURVIVAL,
                new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false), true, WorldDataConfiguration.DEFAULT);
        minecraft.createWorldOpenFlows().createFreshLevel(name, settings, new WorldOptions(0L, false, false),
                registries -> registries.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).value()
                        .createWorldDimensions(), new TitleScreen());
    }

    static void press(Screen screen, double x, double y) {
        screen.mouseClicked(new MouseButtonEvent(x, y, new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0)), false);
    }

    static void move(Screen screen, double x, double y) {
        screen.mouseDragged(new MouseButtonEvent(x, y, new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0)), 0, 0);
    }

    static void release(Screen screen, double x, double y) {
        screen.mouseReleased(new MouseButtonEvent(x, y, new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0)));
    }

    static void type(Screen screen, String text) {
        text.codePoints().forEach(c -> screen.charTyped(new net.minecraft.client.input.CharacterEvent(c)));
    }

    static void click(Screen screen, double x, double y) {
        screen.mouseClicked(new MouseButtonEvent(x, y, new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0)), false);
    }

    static void doubleClick(Screen screen, double x, double y) {
        screen.mouseClicked(new MouseButtonEvent(x, y, new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0)), true);
    }

    /** Presses, drags and lets go through the screen's own handlers. */
    static void drag(Screen screen, double fromX, double fromY, double toX, double toY) {
        MouseButtonInfo left = new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0);
        screen.mouseClicked(new MouseButtonEvent(fromX, fromY, left), false);
        screen.mouseDragged(new MouseButtonEvent(toX, toY, left), toX - fromX, toY - fromY);
        screen.mouseReleased(new MouseButtonEvent(toX, toY, left));
    }
}
