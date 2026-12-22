package com.itmecasey.barelycore.dev;

import net.minecraft.world.level.material.Fluids;
import com.itmecasey.barelycore.api.client.Themes;
import com.itmecasey.barelycore.api.layout.Rect;
import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.client.Minecraft;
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
    private static ShowcaseControls controls;
    private static ShowcaseStorage storage;
    private static ShowcaseColors colors;
    private static ShowcaseConfig config;
    private static ShowcaseWindow window;
    private static int idle;
    private static int waited;
    private static int wait;
    private static boolean loading;
    private static boolean planned;

    private ShowcaseTour() {
    }

    private static boolean sized;

    public static void tick() {
        if (System.getenv("BARELYCORE_SHOTS") == null) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        // Gallery captures: the launcher's window is small, so the tour sizes it itself.
        if (!sized && System.getenv("BARELYCORE_SIZE") != null) {
            String[] size = System.getenv("BARELYCORE_SIZE").split("x");
            minecraft.getWindow().setWindowed(Integer.parseInt(size[0]), Integer.parseInt(size[1]));
            sized = true;
        }
        if (minecraft.mouseHandler.isMouseGrabbed()) {
            minecraft.mouseHandler.releaseMouse();
        }
        if (java.util.Set.of("appearance", "themes", "restyle", "glyphs").contains(System.getenv("BARELYCORE_SHOTS"))) {
            AppearanceTour.tick(minecraft);
            return;
        }
        if (System.getenv("BARELYCORE_SHOTS").startsWith("config-")) {
            ConfigTour.tick(minecraft, System.getenv("BARELYCORE_SHOTS").equals("config-new"));
            return;
        }
        if (!loading) {
            if (!Mc.loadingOverlay(minecraft) && minecraft.level == null && Mc.screen(minecraft) != null && ++idle > 20) {
                loading = true;
                minecraft.options.pauseOnLostFocus = false;
                idle = 0;
                Mc.createFlatWorld(minecraft, WORLD);
            }
            return;
        }
        if (!planned) {
            if (minecraft.level != null && minecraft.player != null && Mc.screen(minecraft) == null && ++idle > 40) {
                planned = true;
                plan(minecraft);
            }
            if (!planned && ++waited % 200 == 0) {
                LOGGER.info("BARELYCORE-SHOTS waiting: level {} player {} screen {}", minecraft.level != null, minecraft.player != null,
                        Mc.screen(minecraft));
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

    /** Values for the config screen shot; called while the mod is being constructed. */
    public static void defineConfig() {
        var synced = com.itmecasey.barelycore.api.config.BarelyCoreConfigs.builder("barelycore",
                com.itmecasey.barelycore.api.config.BarelyCoreConfigs.Side.SYNCED, "barelycore-dev-synced.toml");
        synced.push("farming");
        synced.comment("Crops grow back").define("replant", true);
        synced.comment("Blocks a harvest reaches").define("harvestRange", 3, 1, 9);
        synced.comment("Growth speed").define("growthSpeed", 1.5, 0.1, 10.0);
        synced.comment("What it plants first").define("firstCrop", "minecraft:wheat");
        synced.comment("How it works").define("workMode", DevMode.FILLED);
        synced.pop();
        synced.register();
        var config = com.itmecasey.barelycore.api.config.BarelyCoreConfigs.builder("barelycore",
                com.itmecasey.barelycore.api.config.BarelyCoreConfigs.Side.CLIENT, "barelycore-dev.toml");
        config.comment("Shows the sounds toggle").define("playSounds", true);
        config.comment("How far it reaches").define("maxRange", 8, 1, 16);
        config.comment("Seconds between runs").define("interval", 600, 1, 100000);
        config.comment("A fraction of the whole").define("opacity", 0.75, 0.0, 1.0);
        config.comment("The name on the sign").define("signText", "Barely Core");
        config.comment("How it is drawn").define("drawMode", DevMode.FILLED);
        config.push("advancedSettings");
        for (int i = 1; i <= 9; i++) {
            config.comment("Advanced value " + i).define("advancedValue" + i, i, 0, 20);
        }
        config.pop();
        config.register();
        com.itmecasey.barelycore.api.client.BarelyCoreClient.configScreen("barelycore");
    }

    /** An enum for the config screen shot. */
    public enum DevMode { OUTLINE, FILLED, STRIPED }

    /** Only the window page: run with {@code BARELYCORE_SHOTS=window}. */
    private static void planWindow(Minecraft minecraft, boolean alone) {
        String[] themes = alone ? new String[] {"dark", "light", "monolith"} : new String[] {"light", "dark"};
        // The advancement toast and chat line of the overlay checks are gone by then.
        STEPS.add(() -> wait = 260);
        for (String theme : themes) {
            STEPS.add(() -> {
                Themes.select(theme);
                window = new ShowcaseWindow(minecraft.player.getInventory());
                Mc.setScreen(minecraft, window);
            });
            if (theme.equals(themes[0])) {
                STEPS.add(ShowcaseTour::windowChecks);
            }
            STEPS.add(() -> {
                Rect toggle = window.sidePanel.toggleArea();
                Mc.click(window, toggle.x() + 6, toggle.y() + 6);
                hoverSlot(1);
            });
            STEPS.add(() -> shot(theme + "_window_empty_slot"));
            STEPS.add(() -> hoverSlot(0));
            STEPS.add(() -> shot(theme + "_window_used_slot"));
            STEPS.add(() -> {
                window.preview.open();
                window.hoverX = window.preview.left() + window.preview.windowWidth() - 9;
                window.hoverY = window.preview.top() + 10;
            });
            STEPS.add(() -> shot(theme + "_window_over"));
        }
        for (boolean night : new boolean[] {false, true}) {
            STEPS.add(() -> {
                Themes.select("light");
                Mc.setScreen(minecraft, null);
                var server = minecraft.getSingleplayerServer();
                server.execute(() -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),
                        night ? "time set midnight" : "time set noon"));
                wait = 60;
            });
            STEPS.add(() -> shot(night ? "models_night" : "models_day"));
        }
    }

    private static void hoverSlot(int slot) {
        Rect box = ShowcaseWindow.STRIP.slot(slot).move(window.panelLeft(), window.panelTop());
        window.hoverX = box.x() + 8;
        window.hoverY = box.y() + 8;
    }

    private static void windowChecks() {
        Rect area = window.strip.area();
        check("strip level with the window", area.y() == window.panelTop());
        check("strip 2 px from the window", area.x() == window.panelLeft() + window.panelWidth() + 2);
        Rect full = ShowcaseWindow.STRIP.slot(0).move(window.panelLeft(), window.panelTop());
        Rect empty = ShowcaseWindow.STRIP.slot(1).move(window.panelLeft(), window.panelTop());
        var used = window.strip.tooltip(full.x() + 5, full.y() + 5);
        check("used slot names its card first", used.size() == 3 && used.get(0).getString().equals("Ender Pearl"));
        check("empty slot lists what fits", window.strip.tooltip(empty.x() + 5, empty.y() + 5).size() == 3);
        check("strip lets clicks through", !window.strip.isMouseOver(full.x() + 5, full.y() + 5));
        check("strip counts as inside", !window.outside(full.x() + 5, full.y() + 5));
        Rect toggle = window.sidePanel.toggleArea();
        Mc.click(window, toggle.x() + 6, toggle.y() + 6);
        Rect side = window.sidePanel.windowArea();
        check("sides window is small", side.width() == 48 && side.height() == 48);
        var bottom = com.itmecasey.barelycore.api.layout.FaceLabel.BOTTOM;
        Rect face = com.itmecasey.barelycore.api.layout.GlyphSidePanelLayout.sidesOnly().face(bottom).move(side.x(), side.y());
        Mc.click(window, face.x() + 5, face.y() + 5);
        check("side cycles", window.faces.state(bottom) == com.itmecasey.barelycore.api.gui.FaceState.IMPORT);
        window.faces.reset();
        Mc.click(window, toggle.x() + 6, toggle.y() + 6);

        Mc.click(window, window.opener.getX() + 6, window.opener.getY() + 6);
        var preview = window.preview;
        check("window opens", preview.isOpen());
        int left = preview.left();
        int top = preview.top();
        int button = preview.start.getX();
        Mc.drag(window, left + 50, top + 6, left + 70, top + 16);
        check("window drags", preview.left() == left + 20 && preview.top() == top + 10 && preview.start.getX() == button + 20);
        check("screen under it stays", window.opener.getX() == window.panelLeft() + 8);
        Mc.click(window, preview.start.getX() + 6, preview.start.getY() + 6);
        Mc.release(window, preview.start.getX() + 6, preview.start.getY() + 6);
        check("window button", preview.started == 1);
        Mc.click(window, preview.amount.getX() + 4, preview.amount.getY() + 4);
        Mc.release(window, preview.amount.getX() + 4, preview.amount.getY() + 4);
        Mc.type(window, "12e");
        check("window text field", preview.amount.getValue().equals("12e") && preview.isOpen());
        Mc.click(window, window.opener.getX() + 6, window.opener.getY() + 6);
        check("nothing under it is clicked", preview.isOpen() && preview.amount.getValue().equals("12e"));
        Mc.click(window, preview.left() + preview.windowWidth() - 9, preview.top() + 10);
        check("window close button", !preview.isOpen() && window.closed == 1);
        preview.open();
        check("window place remembered", preview.left() == left + 20 && preview.top() == top + 10);
        for (int click = 0; click < 2; click++) {
            Mc.click(window, preview.left() + 50, preview.top() + 6);
            Mc.release(window, preview.left() + 50, preview.top() + 6);
        }
        check("window double click centers", preview.left() == (window.width - preview.windowWidth()) / 2
                && preview.top() == (window.height - preview.windowHeight()) / 2);
        preview.close();
    }

    private static void plan(Minecraft minecraft) {
        boolean windowOnly = System.getenv("BARELYCORE_SHOTS").equals("window");
        planWindow(minecraft, windowOnly);
        if (windowOnly) {
            STEPS.add(() -> {
                Themes.select("light");
                LOGGER.info("BARELYCORE-SHOTS DONE");
                minecraft.stop();
            });
            return;
        }
        for (String theme : new String[] {"light", "medium", "dark"}) {
            STEPS.add(() -> {
                Themes.select(theme);
                open(minecraft, false);
            });
            STEPS.add(() -> {
                if (theme.equals("light")) {
                    checks();
                } else {
                    Rect toggle = screen.sidePanel.toggleArea();
                    click(toggle.x() + 6, toggle.y() + 6);
                }
            });
            STEPS.add(() -> shot(theme));
            STEPS.add(() -> open(minecraft, true));
            STEPS.add(() -> {
                screen.list.mouseScrolled(screen.list.getX() + 5, screen.list.getY() + 5, 0, -1);
                if (theme.equals("light")) {
                    check("list scrolls", screen.list.scrolled() > 0);
                    click(screen.checkBox.getX() + 6, screen.checkBox.getY() + 6);
                    check("check box", !screen.checked);
                    click(screen.secondChoice.getX() + 6, screen.secondChoice.getY() + 6);
                    check("radio button", screen.choice == 1);
                    click(screen.slide.getX() + 6, screen.slide.getY() + 6);
                    check("slide switch", !screen.slid);
                    check("upgrade strip area", screen.extraAreas().size() == 2);
                }
            });
            STEPS.add(() -> shot(theme + "_list"));
            STEPS.add(() -> {
                controls = new ShowcaseControls(minecraft.player.getInventory());
                Mc.setScreen(minecraft, controls);
            });
            STEPS.add(() -> {
                if (theme.equals("light")) {
                    controlChecks();
                }
            });
            STEPS.add(() -> shot(theme + "_controls"));
            STEPS.add(() -> Mc.click(controls, controls.dropdown.getX() + 6, controls.dropdown.getY() + 6));
            STEPS.add(() -> shot(theme + "_dropdown"));
            STEPS.add(() -> {
                controls.dropdown.close();
                Mc.click(controls, controls.delete.getX() + 6, controls.delete.getY() + 6);
            });
            STEPS.add(() -> shot(theme + "_confirm"));
            STEPS.add(() -> {
                colors = new ShowcaseColors(minecraft.player.getInventory());
                Mc.setScreen(minecraft, colors);
            });
            STEPS.add(() -> {
                if (theme.equals("light")) {
                    wheelChecks();
                }
            });
            STEPS.add(() -> shot(theme + "_wheel"));
            STEPS.add(() -> {
                storage = new ShowcaseStorage(minecraft.player.getInventory());
                Mc.setScreen(minecraft, storage);
            });
            STEPS.add(() -> {
                if (theme.equals("light")) {
                    storageChecks();
                }
            });
            STEPS.add(() -> shot(theme + "_storage"));
            STEPS.add(() -> {
                config = new ShowcaseConfig();
                Mc.setScreen(minecraft, config);
            });
            STEPS.add(() -> shot(theme + "_config"));
            STEPS.add(() -> {
                if (theme.equals("light")) {
                    configChecks(minecraft);
                }
            });
        }
        STEPS.add(() -> {
            Themes.select("light");
            Mc.setScreen(minecraft, com.itmecasey.barelycore.api.client.BarelyCoreClient.createConfigScreen("barelycore", null));
        });
        STEPS.add(() -> shot("core_config"));
        STEPS.add(() -> {
            var current = Mc.screen(minecraft);
            check("config screen opens", current instanceof com.itmecasey.barelycore.api.client.screen.CoreConfigScreen);
            var entries = com.itmecasey.barelycore.api.config.BarelyCoreConfigs.entries("barelycore");
            check("config entries", entries.size() == 5 + 6 + 9);
            entries.get(5).set(false);
            check("config change", !((Boolean) entries.get(5).value()));
            entries.get(5).reset();
            var core = (com.itmecasey.barelycore.api.client.screen.CoreConfigScreen) current;
            Mc.click(core, core.panelLeft() + 10 + 66 + 6, core.panelTop() + core.panelHeight() - 18 + 6);
        });
        STEPS.add(() -> shot("core_config_page2"));
        int[] home = new int[4];
        STEPS.add(() -> {
            Themes.select("light");
            open(minecraft, false);
        });
        STEPS.add(() -> {
            home[0] = screen.panelLeft();
            home[1] = screen.panelTop();
            home[2] = screen.importButton.getX();
            home[3] = screen.sidePanel.toggleArea().x();
            Mc.drag(screen, home[0] + 60, home[1] + 6, home[0] + 100, home[1] + 14);
            check("screen moves", screen.panelLeft() == home[0] + 40 && screen.panelTop() == home[1] + 8);
            check("widgets move", screen.importButton.getX() == home[2] + 40);
            check("side button moves", screen.sidePanel.toggleArea().x() == home[3] + 40);
        });
        STEPS.add(() -> open(minecraft, false));
        STEPS.add(() -> {
            check("position remembered", screen.panelLeft() == home[0] + 40 && screen.panelTop() == home[1] + 8);
            Rect toggle = screen.sidePanel.toggleArea();
            click(toggle.x() + 6, toggle.y() + 6);
            var window = screen.sidePanel.windowArea();
            check("window follows", window.y() == screen.panelTop() && window.right() < screen.panelLeft());
            check("window area excluded", screen.extraAreas().stream().anyMatch(area -> area.equals(window)));
        });
        STEPS.add(() -> shot("moved"));
        STEPS.add(() -> {
            Mc.doubleClick(screen, screen.panelLeft() + 60, screen.panelTop() + 6);
            check("double click resets", screen.panelLeft() == home[0] && screen.panelTop() == home[1]);
        });
        STEPS.add(() -> open(minecraft, true));
        STEPS.add(() -> {
            Mc.drag(screen, screen.panelLeft() + 60, screen.panelTop() + 6, 2000, 2000);
            int right = screen.panelLeft() + screen.panelWidth();
            check("kept on screen", right + 27 <= screen.width && screen.panelTop() + screen.panelHeight() <= screen.height);
            check("strip follows", screen.extraAreas().stream().anyMatch(area -> area.x() == right + 1));
            Mc.doubleClick(screen, screen.panelLeft() + 60, screen.panelTop() + 6);
        });
        STEPS.add(() -> {
            Themes.select("light");
            open(minecraft, false);
        });
        STEPS.add(() -> {
            click(screen.panelLeft() + screen.panelWidth() - 9, screen.panelTop() + 10);
            check("close button", Mc.screen(minecraft) == null);
        });
        STEPS.add(() -> {
            Themes.select("light");
            LOGGER.info("BARELYCORE-SHOTS DONE");
            minecraft.stop();
        });
    }

    private static void open(Minecraft minecraft, boolean second) {
        screen = ShowcaseScreen.page(minecraft.player.getInventory(), second);
        Mc.setScreen(minecraft, screen);
    }

    private static void checks() {
        click(screen.importButton.getX() + 6, screen.importButton.getY() + 6);
        check("button click", screen.presses == 1);
        click(screen.ghostSlot.getX() + 9, screen.ghostSlot.getY() + 9);
        check("ghost slot click", screen.presses == 2);
        screen.ghostTargets().get(0).acceptGhost(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.EMERALD, 5));
        check("ghost drop", screen.filter.getCount() == 1);
        Rect toggle = screen.sidePanel.toggleArea();
        click(toggle.x() + 6, toggle.y() + 6);
        check("panel opens", screen.sidePanel.isOpen());
        Rect window = screen.sidePanel.windowArea();
        check("panel counts as inside", !screen.outside(window.x() + 3, window.y() + window.height() - 3));
        check("far away is outside", screen.outside(1, 1));
        check("viewer areas", screen.extraAreas().size() == 3);
        var face = new com.itmecasey.barelycore.api.layout.GlyphSidePanelLayout(3)
                .face(com.itmecasey.barelycore.api.layout.FaceLabel.BOTTOM).move(window.x(), window.y());
        click(face.x() + 5, face.y() + 5);
        check("face cycles", screen.faces.state(com.itmecasey.barelycore.api.layout.FaceLabel.BOTTOM)
                == com.itmecasey.barelycore.api.gui.FaceState.IMPORT);
        screen.faces.reset();
    }

    private static void storageChecks() {
        int x = storage.grid.getX();
        int y = storage.grid.getY();
        Mc.click(storage, x + 27, y + 9);
        check("grid click", storage.picked == 1);
        storage.grid.mouseScrolled(x + 9, y + 9, 0, -1);
        check("grid scrolls", storage.grid.scrolled() == 1);
        Mc.click(storage, x + 9, y + 9);
        check("grid click after scroll", storage.picked == 8);
        storage.grid.mouseScrolled(x + 9, y + 9, 0, 1);
        check("fluid drop", storage.empty.acceptsFluid(Fluids.LAVA));
        storage.empty.acceptFluid(Fluids.LAVA);
        check("fluid set", storage.fluid == Fluids.LAVA);
        storage.fluid = Fluids.WATER;
        Mc.click(storage, storage.area.getX() + 8, storage.area.getY() + 14);
        check("area click", storage.line == 1);
        storage.area.mouseScrolled(storage.area.getX() + 8, storage.area.getY() + 8, 0, -2);
        check("area scrolls", storage.area.scrolled() == 20);
        storage.area.mouseScrolled(storage.area.getX() + 8, storage.area.getY() + 8, 0, 2);
    }

    private static void configChecks(Minecraft minecraft) {
        Mc.click(config, config.box.getX() + 3, config.box.getY() + 6);
        check("config check box", !config.sounds);
        Mc.click(config, config.button.getX() + 6, config.button.getY() + 6);
        check("config button", config.done == 1);
        int left = config.panelLeft();
        int buttonX = config.button.getX();
        Mc.drag(config, left + 60, config.panelTop() + 6, left + 90, config.panelTop() + 6);
        check("config moves", config.panelLeft() == left + 30 && config.button.getX() == buttonX + 30);
        Mc.doubleClick(config, config.panelLeft() + 60, config.panelTop() + 6);
        Mc.click(config, config.panelLeft() + config.panelWidth() - 9, config.panelTop() + 10);
        check("config closes", Mc.screen(minecraft) == null);
    }

    private static void controlChecks() {
        Mc.click(controls, controls.slider.getX() + 3, controls.slider.getY() + 6);
        check("slider", controls.amount == 0);
        controls.amount = 65;
        Mc.click(controls, controls.stepper.getX() + controls.stepper.getWidth() - 6, controls.stepper.getY() + 6);
        check("stepper", controls.count == 5);
        Mc.click(controls, controls.dropdown.getX() + 6, controls.dropdown.getY() + 6);
        check("dropdown opens", controls.dropdown.isOpen());
        Mc.click(controls, controls.dropdown.getX() + 6, controls.dropdown.getY() + 12 + 1 + 12 + 6);
        check("dropdown picks", controls.option == 1 && !controls.dropdown.isOpen());
        Mc.click(controls, controls.delete.getX() + 6, controls.delete.getY() + 6);
        check("confirm opens", controls.confirm.isOpen());
        var yes = controls.confirm.yesButton();
        Mc.click(controls, yes.x() + 3, yes.y() + 3);
        check("confirm yes", controls.deleted && !controls.confirm.isOpen());
        Mc.click(controls, controls.colors.getX() + 13 * 3 + 6, controls.colors.getY() + 13 + 6);
        check("color picker", controls.dye == 11);
    }

    private static void wheelChecks() {
        int x = colors.wheel.getX();
        int y = colors.wheel.getY();
        Mc.click(colors, x + 40, y + 40);
        Mc.release(colors, x + 40, y + 40);
        check("wheel click", colors.picks == 1);
        Mc.press(colors, x + 40, y + 40);
        for (int step = 1; step <= 8; step++) {
            Mc.move(colors, x + 40 + step * 5, y + 40);
        }
        check("wheel quiet while dragging", colors.picks == 1);
        Mc.release(colors, x + 80, y + 40);
        check("wheel picks on release", colors.picks == 2 && (colors.color >> 8 & 0xFF) < 16
                && (colors.color & 0xFF) < 16 && (colors.color >> 16 & 0xFF) > 150);
        Mc.drag(colors, x + 88, y + 40, x + 88, y + 200);
        check("wheel brightness", colors.picks == 3 && colors.color == 0);
        int row = y + 80 + 4 + 6;
        Mc.click(colors, x + 60, row);
        Mc.release(colors, x + 60, row);
        colors.wheel.field().setValue("");
        Mc.type(colors, "3fe08a");
        check("wheel hex field", colors.picks == 4 && colors.color == 0x3FE08A);
    }

    private static void click(double x, double y) {
        Mc.click(screen, x, y);
    }

    private static void check(String name, boolean ok) {
        LOGGER.info("BARELYCORE-SHOTS {} {}", ok ? "PASS" : "FAIL", name);
    }

    private static void shot(String name) {
        Minecraft minecraft = Minecraft.getInstance();
        Mc.screenshot(minecraft, "barelycore_" + name + ".png", () -> LOGGER.info("BARELYCORE-SHOTS saved {}", name));
    }
}
