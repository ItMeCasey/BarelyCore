package com.itmecasey.barelycore.dev;

import com.itmecasey.barelycore.api.client.Themes;
import com.itmecasey.barelycore.api.layout.Rect;
import com.mojang.blaze3d.platform.InputConstants;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Development-only tour: with {@code BARELYCORE_SHOTS} set, opens a flat world, shows the showcase screen in every
 * theme, clicks its widgets through the screen's own handlers, saves screenshots and quits. It never touches the real
 * mouse or keyboard.
 */
public final class ShowcaseTour {
    private static final Logger LOGGER = LoggerFactory.getLogger("barelycore");
    private static final String WORLD = "barelycore_shots";
    private static final Deque<Runnable> STEPS = new ArrayDeque<>();
    private static ShowcaseScreen screen;
    private static int idle;
    private static int wait;
    private static boolean loading;
    private static boolean planned;

    private ShowcaseTour() {
    }

    public static void tick() {
        if (System.getenv("BARELYCORE_SHOTS") == null) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.mouseHandler.isMouseGrabbed()) {
            minecraft.mouseHandler.releaseMouse();
        }
        if (!loading) {
            if (minecraft.gui.overlay() == null && minecraft.level == null && minecraft.gui.screen() != null && ++idle > 20) {
                loading = true;
                idle = 0;
                createWorld(minecraft);
            }
            return;
        }
        if (!planned) {
            if (minecraft.level != null && minecraft.player != null && minecraft.gui.screen() == null && ++idle > 40) {
                planned = true;
                plan(minecraft);
            }
            return;
        }
        if (--wait > 0) {
            return;
        }
        Runnable step = STEPS.poll();
        if (step != null) {
            wait = 10;
            step.run();
        }
    }

    private static void createWorld(Minecraft minecraft) {
        minecraft.options.pauseOnLostFocus = false;
        LevelStorageSource source = minecraft.getLevelSource();
        if (source.levelExists(WORLD)) {
            try (LevelStorageSource.LevelStorageAccess access = source.createAccess(WORLD)) {
                access.deleteLevel();
            } catch (IOException e) {
                LOGGER.warn("BARELYCORE-SHOTS could not delete the old world", e);
            }
        }
        LevelSettings settings = new LevelSettings(WORLD, GameType.SURVIVAL,
                new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false), true, WorldDataConfiguration.DEFAULT);
        minecraft.createWorldOpenFlows().createFreshLevel(WORLD, settings, new WorldOptions(0L, false, false),
                registries -> registries.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).value()
                        .createWorldDimensions(), new TitleScreen());
    }

    private static void plan(Minecraft minecraft) {
        STEPS.add(() -> {
            Themes.select("light");
            screen = new ShowcaseScreen(minecraft.player.getInventory());
            minecraft.gui.setScreen(screen);
        });
        STEPS.add(() -> shot("light"));
        STEPS.add(() -> {
            click(screen.importButton.getX() + 10, screen.importButton.getY() + 10);
            check("button click", screen.presses == 1);
            click(screen.ghostSlot.getX() + 9, screen.ghostSlot.getY() + 9);
            check("ghost slot click", screen.presses == 2);
            screen.ghostTargets().getFirst().acceptGhost(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.EMERALD, 5));
            check("ghost drop", screen.filter.getCount() == 1);
            Rect toggle = screen.sidePanel.toggleArea();
            click(toggle.x() + 8, toggle.y() + 8);
            check("panel opens", screen.sidePanel.isOpen());
            Rect window = screen.sidePanel.windowArea();
            check("panel counts as inside", !screen.outside(window.x() + 3, window.y() + window.height() - 3));
            check("far away is outside", screen.outside(1, 1));
            check("viewer areas", screen.extraAreas().size() == 2);
        });
        STEPS.add(() -> shot("light_panel"));
        STEPS.add(() -> Themes.select("medium"));
        STEPS.add(() -> shot("medium"));
        STEPS.add(() -> Themes.select("dark"));
        STEPS.add(() -> shot("dark"));
        STEPS.add(() -> {
            Themes.select("light");
            LOGGER.info("BARELYCORE-SHOTS DONE");
            minecraft.stop();
        });
    }

    private static void click(double x, double y) {
        screen.mouseClicked(new MouseButtonEvent(x, y, new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0)), false);
    }

    private static void check(String name, boolean ok) {
        LOGGER.info("BARELYCORE-SHOTS {} {}", ok ? "PASS" : "FAIL", name);
    }

    private static void shot(String name) {
        Minecraft minecraft = Minecraft.getInstance();
        Screenshot.grab(minecraft.gameDirectory, "barelycore_" + name + ".png", minecraft.gameRenderer.mainRenderTarget(), 1,
                message -> LOGGER.info("BARELYCORE-SHOTS saved {}", name));
    }
}
