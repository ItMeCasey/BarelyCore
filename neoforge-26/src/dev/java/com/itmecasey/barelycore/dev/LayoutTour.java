package com.itmecasey.barelycore.dev;

import com.itmecasey.barelycore.api.client.BarelyCoreClient;
import com.itmecasey.barelycore.api.client.SearchBox;
import com.itmecasey.barelycore.api.client.screen.CoreConfigScreen;
import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.client.Minecraft;
import org.slf4j.LoggerFactory;

/**
 * Development-only: with {@code BARELYCORE_SHOTS=config-layout}, another mod's config screen ({@code BARELYCORE_MOD}) at
 * 1920x1080 and GUI scales 2 to 4 (first page, a jump from the section list, a search), then {@code /config} in a
 * world.
 */
public final class LayoutTour {
    private static final Deque<Runnable> STEPS = new ArrayDeque<>();
    private static boolean planned;
    private static int idle;
    private static int wait;

    private LayoutTour() {
    }

    public static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (!planned) {
            if (Mc.loadingOverlay(minecraft) || Mc.screen(minecraft) == null || ++idle < 40) {
                return;
            }
            planned = true;
            plan(minecraft, System.getenv().getOrDefault("BARELYCORE_MOD", "barelycore"));
        }
        if (--wait <= 0 && !STEPS.isEmpty()) {
            wait = 15;
            STEPS.poll().run();
        }
    }

    private static void plan(Minecraft minecraft, String mod) {
        STEPS.add(() -> minecraft.getWindow().setWindowed(1920, 1080));
        for (int scale = 2; scale <= 4; scale++) {
            int wanted = scale;
            String name = "config_scale" + scale;
            STEPS.add(() -> {
                minecraft.options.guiScale().set(wanted);
                minecraft.resizeGui();
            });
            STEPS.add(() -> Mc.setScreen(minecraft, BarelyCoreClient.createConfigScreen(mod, null)));
            STEPS.add(() -> shot(name + "_first"));
            STEPS.add(() -> {
                CoreConfigScreen screen = (CoreConfigScreen) Mc.screen(minecraft);
                check(name + " fits", screen.panelLeft() >= 0 && screen.panelTop() >= 0
                        && screen.panelLeft() + screen.panelWidth() <= screen.width
                        && screen.panelTop() + screen.panelHeight() <= screen.height);
                // The eighth name in the section list.
                int x = screen.panelLeft() + 20;
                int y = screen.panelTop() + 22 + 18 + 2 + 7 * 12 + 5;
                Mc.click(screen, x, y);
                Mc.release(screen, x, y);
            });
            STEPS.add(() -> shot(name + "_jump"));
            STEPS.add(() -> search(minecraft, "speed"));
            STEPS.add(() -> shot(name + "_search"));
            STEPS.add(() -> search(minecraft, ""));
        }
        STEPS.add(() -> {
            minecraft.options.guiScale().set(2);
            minecraft.resizeGui();
            minecraft.options.pauseOnLostFocus = false;
            Mc.createFlatWorld(minecraft, "barelycore_layout" + System.currentTimeMillis());
        });
        STEPS.add(() -> command(minecraft, mod));
    }

    /** Waits for the world, types the command, and checks the screen it opens. */
    private static void command(Minecraft minecraft, String mod) {
        if (minecraft.player == null || minecraft.level == null || Mc.screen(minecraft) != null) {
            STEPS.add(() -> command(minecraft, mod));
            return;
        }
        STEPS.add(() -> minecraft.player.connection.sendCommand("config " + mod));
        STEPS.add(() -> {
            check("command opens the screen", Mc.screen(minecraft) instanceof CoreConfigScreen);
            shot("config_command");
        });
        STEPS.add(() -> {
            LoggerFactory.getLogger("barelycore").info("BARELYCORE-SHOTS DONE");
            minecraft.stop();
        });
    }

    private static void search(Minecraft minecraft, String words) {
        Mc.screen(minecraft).children().stream().filter(SearchBox.class::isInstance)
                .map(SearchBox.class::cast).findFirst().orElseThrow().setValue(words);
    }

    private static void check(String name, boolean ok) {
        LoggerFactory.getLogger("barelycore").info("BARELYCORE-SHOTS {} {}", ok ? "PASS" : "FAIL", name);
    }

    private static void shot(String name) {
        Mc.screenshot(Minecraft.getInstance(), "barelycore_" + name + ".png", () -> {});
    }
}
