package com.itmecasey.barelycore.dev;

import com.itmecasey.barelycore.api.client.BarelyCoreClient;
import com.itmecasey.barelycore.api.client.screen.CoreConfigScreen;
import com.itmecasey.barelycore.api.config.BarelyCoreConfigs;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import org.slf4j.LoggerFactory;

/**
 * Development-only checks of synced values in the config screen. {@code BARELYCORE_SHOTS=config-new}: a default is set
 * on the title screen and a new world starts with it. {@code config-world}: a world made without defaults is changed
 * from inside, and only that world changes.
 */
final class ConfigTour {
    private static final String FILE = "barelycore-dev-synced.toml";
    private static final String WORLD = "barelycore_shots";
    private static final Deque<Runnable> STEPS = new ArrayDeque<>();
    private static boolean loading;
    private static boolean planned;
    private static int idle;
    private static int wait;

    private ConfigTour() {
    }

    static void tick(Minecraft minecraft, boolean fresh) {
        Path game = minecraft.gameDirectory.toPath();
        Path defaults = game.resolve("defaultconfigs").resolve(FILE);
        Path shared = game.resolve("config").resolve(FILE);
        if (!loading) {
            if (Mc.loadingOverlay(minecraft) || Mc.screen(minecraft) == null || ++idle < 20) {
                return;
            }
            if (idle == 20) {
                delete(defaults);
                delete(shared);
                if (fresh) {
                    STEPS.add(() -> open(minecraft));
                    STEPS.add(() -> shot("config_menu_default"));
                    STEPS.add(() -> {
                        check("menu shows the mod's default", !Files.exists(defaults));
                        slide(minecraft, 52);
                    });
                    STEPS.add(() -> {
                        check("menu edit is saved for new worlds", read(defaults).contains("harvestRange = 7"));
                        open(minecraft);
                    });
                    STEPS.add(() -> shot("config_menu_changed"));
                }
                STEPS.add(() -> {
                    loading = true;
                    minecraft.options.pauseOnLostFocus = false;
                    idle = 0;
                    Mc.createFlatWorld(minecraft, WORLD);
                });
            }
            run();
            return;
        }
        if (!planned) {
            if (minecraft.level != null && minecraft.player != null && ++idle > 220) {
                Mc.setScreen(minecraft, null);
                planned = true;
                plan(minecraft, fresh, defaults, shared);
            }
            return;
        }
        run();
    }

    private static void plan(Minecraft minecraft, boolean fresh, Path defaults, Path shared) {
        STEPS.add(() -> {
            check("world starts with the right value", value() == (fresh ? 7 : 3));
            open(minecraft);
        });
        STEPS.add(() -> shot(fresh ? "config_new_world" : "config_old_world"));
        STEPS.add(() -> slide(minecraft, 68));
        STEPS.add(() -> {
            check("world edit takes", value() == 9);
            check("world edit is in the world's folder", inWorld(minecraft).contains("harvestRange = 9"));
            check("world edit leaves the shared file alone", !read(shared).contains("harvestRange = 9"));
            if (fresh) {
                check("world edit leaves the default alone", read(defaults).contains("harvestRange = 7"));
            } else {
                check("world edit makes no default", !Files.exists(defaults));
            }
            open(minecraft);
        });
        STEPS.add(() -> shot(fresh ? "config_new_world_changed" : "config_old_world_changed"));
        STEPS.add(() -> {
            delete(defaults);
            LoggerFactory.getLogger("barelycore").info("BARELYCORE-SHOTS DONE");
            minecraft.stop();
        });
    }

    private static void run() {
        if (--wait > 0) {
            return;
        }
        Runnable step = STEPS.poll();
        if (step != null) {
            wait = 15;
            step.run();
        }
    }

    private static int value() {
        return (Integer) BarelyCoreConfigs.entries("barelycore").stream()
                .filter(entry -> entry.name().equals("harvestRange")).findFirst().orElseThrow().value();
    }

    private static void open(Minecraft minecraft) {
        Mc.setScreen(minecraft, BarelyCoreClient.createConfigScreen("barelycore", null));
    }

    /** Clicks the Harvest Range slider {@code across} pixels from its left edge. */
    private static void slide(Minecraft minecraft, int across) {
        CoreConfigScreen screen = (CoreConfigScreen) Mc.screen(minecraft);
        int x = screen.panelLeft() + screen.panelWidth() - 10 - 12 - 4 - 100 + across;
        int y = screen.panelTop() + 22 + 2 * 16 + 6;
        Mc.click(screen, x, y);
        Mc.release(screen, x, y);
    }

    private static String inWorld(Minecraft minecraft) {
        Path world = minecraft.gameDirectory.toPath().resolve("saves").resolve(WORLD);
        try (Stream<Path> files = Files.walk(world, 2)) {
            return files.filter(path -> path.getFileName().toString().equals(FILE)).findFirst().map(ConfigTour::read)
                    .orElse("");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static String read(Path file) {
        try {
            return Files.exists(file) ? Files.readString(file) : "";
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void delete(Path file) {
        try {
            Files.deleteIfExists(file);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void check(String name, boolean ok) {
        LoggerFactory.getLogger("barelycore").info("BARELYCORE-SHOTS {} {}", ok ? "PASS" : "FAIL", name);
    }

    private static void shot(String name) {
        Mc.screenshot(Minecraft.getInstance(), "barelycore_" + name + ".png", () -> {});
    }
}
