package com.itmecasey.barelycore.dev;

import com.itmecasey.barelycore.api.client.Themes;
import com.itmecasey.barelycore.api.layout.Rect;
import com.itmecasey.barelycore.internal.AppearanceScreen;
import com.itmecasey.barelycore.internal.AppearanceStore;
import com.itmecasey.barelycore.internal.PanelTextures;
import com.itmecasey.barelycore.internal.ThemeMotion;
import com.itmecasey.barelycore.internal.appearance.Appearance;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.slf4j.LoggerFactory;

/**
 * Development-only checks of the GUI appearance settings ({@code BARELYCORE_SHOTS=appearance}): the button on the
 * Video Settings screen at several GUI scales, the settings screen in each look, a mod screen in those looks, and that
 * patterned panels are not generated again every frame.
 */
final class AppearanceTour {
    private static final Deque<Runnable> STEPS = new ArrayDeque<>();
    private static boolean started;
    private static boolean loading;
    private static boolean planned;
    private static int idle;
    private static int wait;
    private static int made;

    private AppearanceTour() {
    }

    static void tick(Minecraft minecraft) {
        if (!loading) {
            if (Mc.loadingOverlay(minecraft) || Mc.screen(minecraft) == null || ++idle < 20) {
                return;
            }
            if (!started) {
                started = true;
                title(minecraft);
            }
            run();
            return;
        }
        if (!planned) {
            if (minecraft.level != null && minecraft.player != null && ++idle > 220) {
                Mc.setScreen(minecraft, null);
                planned = true;
                world(minecraft);
            }
            return;
        }
        run();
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

    private static void title(Minecraft minecraft) {
        AppearanceStore.set(Appearance.DEFAULT);
        Themes.select("light");
        if (!System.getenv("BARELYCORE_SHOTS").equals("appearance")) {
            toWorld(minecraft);
            return;
        }
        // Small to large: 640x480 at scale 2 is the smallest GUI Minecraft allows, 320x240.
        int[][] sizes = {{640, 480, 2}, {854, 480, 1}, {854, 480, 2}, {1280, 720, 1}, {1280, 720, 2}, {1280, 720, 3}};
        for (int[] size : sizes) {
            String name = size[0] + "x" + size[1] + " scale " + size[2];
            STEPS.add(() -> {
                minecraft.getWindow().setWindowed(size[0], size[1]);
                minecraft.options.guiScale().set(size[2]);
            });
            STEPS.add(() -> Mc.setScreen(minecraft, Mc.videoSettings(minecraft)));
            STEPS.add(() -> {
                checkButton(minecraft, name);
                shot("video_" + size[0] + "_scale" + size[2]);
            });
        }
        STEPS.add(() -> {
            minecraft.getWindow().setWindowed(1280, 720);
            minecraft.options.guiScale().set(3);
        });
        STEPS.add(() -> Mc.setScreen(minecraft, Mc.videoSettings(minecraft)));
        STEPS.add(() -> {
            AbstractWidget button = button(Mc.screen(minecraft));
            if (button != null) {
                Mc.click(Mc.screen(minecraft), Mc.left(button) + 5, Mc.top(button) + 5);
            }
        });
        STEPS.add(() -> {
            check("the Video Settings button opens the appearance screen", Mc.screen(minecraft) instanceof AppearanceScreen);
            shot("appearance_default");
        });
        STEPS.add(() -> AppearanceStore.set(new Appearance(false, 0x2FB5A8, 100, true, 14, 100, 1, 0, 0)));
        STEPS.add(() -> {
            made = PanelTextures.made();
            check("noise is drawn from a texture", made > 0);
            shot("appearance_noise");
            wait = 120;
        });
        STEPS.add(() -> {
            check("frames do not generate textures", PanelTextures.made() == made);
            Themes.select("dark");
            AppearanceStore.set(new Appearance(false, 0xD0508A, 80, true, 26, 65, 3, 55, 55));
        });
        STEPS.add(() -> shot("appearance_dark_gradient"));
        STEPS.add(() -> {
            Themes.select("medium");
            AppearanceStore.set(new Appearance(false, 0x7A6CF0, 100, false, 14, 100, 1, 70, 90));
        });
        STEPS.add(() -> shot("appearance_medium"));
        STEPS.add(() -> {
            AppearanceStore.set(Appearance.DEFAULT.withVanilla(true));
            Mc.setScreen(minecraft, new AppearanceScreen(null));
        });
        STEPS.add(() -> shot("appearance_vanilla"));
        toWorld(minecraft);
    }

    private static void toWorld(Minecraft minecraft) {
        STEPS.add(() -> {
            AppearanceStore.set(Appearance.DEFAULT);
            Themes.select("light");
            Mc.setScreen(minecraft, null);
            loading = true;
            minecraft.options.pauseOnLostFocus = false;
            idle = 0;
            Mc.createFlatWorld(minecraft, "barelycore_shots");
        });
    }

    /** {@code BARELYCORE_SHOTS=themes}: every theme on the showcase pages and with its list of themes open. */
    private static void themes(Minecraft minecraft) {
        List<String> ids = Themes.all().stream().map(theme -> theme.id()).toList();
        check("the pack themes are listed " + ids, ids.size() >= 15);
        STEPS.add(() -> made = PanelTextures.made());
        for (String id : ids) {
            STEPS.add(() -> {
                Themes.select(id);
                check(id + " is selected", Themes.current().id().equals(id));
                ShowcaseScreen page = ShowcaseScreen.page(minecraft.player.getInventory(), false);
                Mc.setScreen(minecraft, page);
                page.sidePanel.setOpen(true);
                wait = 25;
            });
            STEPS.add(() -> shot(id + "_machine"));
            STEPS.add(() -> Mc.setScreen(minecraft, ShowcaseScreen.page(minecraft.player.getInventory(), true)));
            STEPS.add(() -> shot(id + "_lists"));
            STEPS.add(() -> Mc.setScreen(minecraft, new ShowcaseControls(minecraft.player.getInventory())));
            STEPS.add(() -> shot(id + "_controls"));
        }
        STEPS.add(() -> {
            Themes.select("deep_dark");
            Mc.setScreen(minecraft, ShowcaseScreen.page(minecraft.player.getInventory(), false));
        });
        STEPS.add(() -> {
            Screen screen = Mc.screen(minecraft);
            ThemeMotion.progress(0, screen.width / 2, screen.height / 2 + 60, true);
            wait = 6;
        });
        STEPS.add(() -> shot("finish_rings"));
        STEPS.add(() -> {
            Themes.select("copper_age");
            Mc.setScreen(minecraft, new AppearanceScreen(null));
        });
        STEPS.add(() -> {
            Screen screen = Mc.screen(minecraft);
            for (AbstractWidget widget : widgets(screen)) {
                if (widget.getMessage().getString().equals(Component.translatable("gui.barelycore.appearance.mode").getString())) {
                    Mc.click(screen, Mc.left(widget) + 5, Mc.top(widget) + 5);
                }
            }
        });
        STEPS.add(() -> {
            shot("theme_list");
            made = PanelTextures.made();
            wait = 100;
        });
        STEPS.add(() -> {
            check("moving themes do not generate textures every frame", PanelTextures.made() == made);
            Themes.select("light");
            LoggerFactory.getLogger("barelycore").info("BARELYCORE-SHOTS DONE");
            minecraft.stop();
        });
    }

    /** {@code BARELYCORE_SHOTS=restyle}: vanilla's own screens with Restyle Vanilla on, and back to vanilla after. */
    private static void restyle(Minecraft minecraft) {
        String chest = "textures/gui/container/generic_54.png";
        var inventory = minecraft.player.getInventory();
        STEPS.add(() -> {
            if (minecraft.gameMode != null) {
                minecraft.gameMode.setLocalMode(net.minecraft.world.level.GameType.SURVIVAL);
            }
        });
        for (String id : List.of("off", "light", "dark", "copper_age", "deep_dark", "spellbook", "neon_80s", "green_crt", "off_again")) {
            boolean on = !id.startsWith("off");
            STEPS.add(() -> {
                Themes.select(on ? id : "light");
                AppearanceStore.set(Appearance.DEFAULT.withRestyleVanilla(on));
                Mc.setScreen(minecraft, new net.minecraft.client.gui.screens.inventory.ContainerScreen(
                        net.minecraft.world.inventory.ChestMenu.threeRows(1, inventory), inventory, Component.literal("Chest")));
            });
            STEPS.add(() -> {
                check("chest " + id, com.itmecasey.barelycore.internal.VanillaRestyle.repainted(chest) == on);
                shot("restyle_" + id + "_chest");
            });
            STEPS.add(() -> Mc.setScreen(minecraft, new net.minecraft.client.gui.screens.inventory.InventoryScreen(minecraft.player)));
            STEPS.add(() -> shot("restyle_" + id + "_inventory"));
            STEPS.add(() -> {
                // Burning and half done, so the flame and the arrow show.
                var furnace = new net.minecraft.world.inventory.FurnaceMenu(1, inventory);
                int[] values = {100, 200, 100, 200};
                for (int i = 0; i < values.length; i++) {
                    furnace.setData(i, values[i]);
                }
                Mc.setScreen(minecraft, new net.minecraft.client.gui.screens.inventory.FurnaceScreen(furnace, inventory,
                        Component.literal("Furnace")));
            });
            STEPS.add(() -> shot("restyle_" + id + "_furnace"));
            STEPS.add(() -> Mc.setScreen(minecraft, Mc.videoSettings(minecraft)));
            STEPS.add(() -> shot("restyle_" + id + "_video"));
        }
        STEPS.add(() -> {
            Mc.setScreen(minecraft, null);
            minecraft.gameMode.setLocalMode(net.minecraft.world.level.GameType.CREATIVE);
            Themes.select("copper_age");
            AppearanceStore.set(Appearance.DEFAULT.withRestyleVanilla(true));
        });
        STEPS.add(() -> Mc.setScreen(minecraft, new net.minecraft.client.gui.screens.inventory.InventoryScreen(minecraft.player)));
        STEPS.add(() -> { });
        STEPS.add(() -> shot("restyle_creative"));
        STEPS.add(() -> {
            Mc.setScreen(minecraft, null);
            minecraft.reloadResourcePacks();
            wait = 120;
        });
        STEPS.add(() -> Mc.setScreen(minecraft, new net.minecraft.client.gui.screens.inventory.ContainerScreen(
                net.minecraft.world.inventory.ChestMenu.sixRows(1, inventory), inventory, Component.literal("Large Chest"))));
        STEPS.add(() -> {
            check("chest after a resource reload", com.itmecasey.barelycore.internal.VanillaRestyle.repainted(chest));
            shot("restyle_reload_chest");
        });
        STEPS.add(() -> Mc.setScreen(minecraft, Mc.videoSettings(minecraft)));
        STEPS.add(() -> {
            shot("restyle_reload_video");
            AppearanceStore.set(Appearance.DEFAULT);
            Themes.select("light");
        });
        STEPS.add(() -> {
            LoggerFactory.getLogger("barelycore").info("BARELYCORE-SHOTS DONE");
            minecraft.stop();
        });
    }

    /** {@code BARELYCORE_SHOTS=glyphs}: every glyph, over the resource pack that {@code client_tour.py} makes for it. */
    private static void glyphs(Minecraft minecraft) {
        var names = com.itmecasey.barelycore.api.gui.Glyph.ATLAS;
        STEPS.add(() -> {
            Themes.select("dark");
            Mc.setScreen(minecraft, new com.itmecasey.barelycore.api.client.screen.CoreScreen(Component.literal("Glyphs"), 300, 200) {
                @Override
                protected void drawBackground(com.itmecasey.barelycore.api.client.Canvas canvas, int mouseX, int mouseY, float partialTick) {
                    super.drawBackground(canvas, mouseX, mouseY, partialTick);
                    for (int i = 0; i < names.size(); i++) {
                        canvas.glyphIn(com.itmecasey.barelycore.api.gui.Glyph.named(names.get(i)), panelLeft() + 10 + i % 15 * 18,
                                panelTop() + 22 + i / 15 * 18, 18, 18, 0xFFFFFFFF);
                    }
                }
            });
        });
        STEPS.add(() -> {
            shot("glyphs");
            check("a pack replaces one glyph", com.itmecasey.barelycore.internal.GlyphStore.art(
                    com.itmecasey.barelycore.api.gui.Glyph.SORT).texture().endsWith("glyph/sort.png"));
            check("a pack's old atlas is used", com.itmecasey.barelycore.internal.GlyphStore.art(
                    com.itmecasey.barelycore.api.gui.Glyph.BATTERY).texture().endsWith("glyphs.png"));
            check("icons the old atlas lacks keep their look", com.itmecasey.barelycore.internal.GlyphStore.art(
                    com.itmecasey.barelycore.api.gui.Glyph.GRAPH).texture().endsWith("glyphs_default.png"));
        });
        STEPS.add(() -> {
            LoggerFactory.getLogger("barelycore").info("BARELYCORE-SHOTS DONE");
            minecraft.stop();
        });
    }

    private static void world(Minecraft minecraft) {
        if (System.getenv("BARELYCORE_SHOTS").equals("glyphs")) {
            glyphs(minecraft);
            return;
        }
        if (System.getenv("BARELYCORE_SHOTS").equals("restyle")) {
            restyle(minecraft);
            return;
        }
        if (System.getenv("BARELYCORE_SHOTS").equals("themes")) {
            themes(minecraft);
            return;
        }
        // Older versions need a screen to come back to.
        STEPS.add(() -> Mc.setScreen(minecraft, new AppearanceScreen(null)));
        STEPS.add(() -> Mc.setScreen(minecraft, Mc.videoSettings(minecraft)));
        STEPS.add(() -> {
            checkButton(minecraft, "in a world");
            shot("video_in_world");
        });
        mod(minecraft, "mod_barely", "light", Appearance.DEFAULT);
        mod(minecraft, "mod_vanilla", "light", Appearance.DEFAULT.withVanilla(true));
        mod(minecraft, "mod_dark_noise", "dark", new Appearance(false, 0x2FB5A8, 90, true, 18, 100, 2, 40, 45));
        STEPS.add(() -> {
            AppearanceStore.set(Appearance.DEFAULT);
            AppearanceStore.save();
            Themes.select("light");
            LoggerFactory.getLogger("barelycore").info("BARELYCORE-SHOTS DONE");
            minecraft.stop();
        });
    }

    private static void mod(Minecraft minecraft, String name, String mode, Appearance look) {
        STEPS.add(() -> {
            Themes.select(mode);
            AppearanceStore.set(look);
            Mc.setScreen(minecraft, ShowcaseScreen.page(minecraft.player.getInventory(), false));
        });
        STEPS.add(() -> shot(name));
    }

    private static AbstractWidget button(Screen screen) {
        String name = Component.translatable("gui.barelycore.appearance").getString();
        for (AbstractWidget widget : widgets(screen)) {
            if (widget.getMessage().getString().equals(name)) {
                return widget;
            }
        }
        return null;
    }

    private static List<AbstractWidget> widgets(GuiEventListener parent) {
        List<AbstractWidget> found = new ArrayList<>();
        if (parent instanceof ContainerEventHandler container) {
            for (GuiEventListener child : container.children()) {
                // Rows of a list keep old positions while scrolled out of sight, and the list starts below the header.
                if (child instanceof net.minecraft.client.gui.components.AbstractSelectionList) {
                    continue;
                }
                // A scrolling list counts as itself: its rows keep positions while scrolled out of sight.
                if (child instanceof AbstractWidget widget) {
                    found.add(widget);
                } else {
                    found.addAll(widgets(child));
                }
            }
        }
        return found;
    }

    private static void checkButton(Minecraft minecraft, String name) {
        Screen screen = Mc.screen(minecraft);
        AbstractWidget mine = button(screen);
        check("Video Settings has the button, " + name, mine != null);
        if (mine == null) {
            return;
        }
        Rect area = new Rect(Mc.left(mine), Mc.top(mine), mine.getWidth(), mine.getHeight());
        List<String> hits = new ArrayList<>();
        for (AbstractWidget other : widgets(screen)) {
            if (other != mine && Mc.left(other) < area.right() && Mc.left(other) + other.getWidth() > area.x()
                    && Mc.top(other) < area.bottom() && Mc.top(other) + other.getHeight() > area.y()) {
                hits.add(other.getMessage().getString());
            }
        }
        boolean inside = area.x() >= 0 && area.right() <= screen.width;
        check("the button overlaps nothing, " + name + " (" + screen.width + "x" + screen.height + ", width "
                + mine.getWidth() + ") " + hits, hits.isEmpty() && inside && mine.getWidth() >= 50);
    }

    private static void check(String name, boolean ok) {
        LoggerFactory.getLogger("barelycore").info("BARELYCORE-SHOTS {} {}", ok ? "PASS" : "FAIL", name);
    }

    private static void shot(String name) {
        Mc.screenshot(Minecraft.getInstance(), "barelycore_" + name + ".png", () -> {});
    }
}
