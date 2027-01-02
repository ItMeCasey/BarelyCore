package com.itmecasey.barelycore.internal;

import com.itmecasey.barelycore.api.theme.Theme;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import com.itmecasey.barelycore.internal.appearance.Appearance;
import com.itmecasey.barelycore.internal.theme.ThemeImage;
import com.itmecasey.barelycore.internal.theme.VanillaArt;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.slf4j.LoggerFactory;

/**
 * Restyle Vanilla: Minecraft's own container backgrounds, buttons and sliders in the chosen theme. Nothing is shipped or
 * reloaded: a texture is repainted from the loaded one the first time it is drawn after a change.
 */
public final class VanillaRestyle {
    private static final int BUTTON_WIDTH = 200;
    private static final int BUTTON_HEIGHT = 20;
    private static final int LABEL = 0x404040;
    /** How long after a container background its labels are drawn, at most. */
    private static final long LABELS_FOLLOW = 100_000_000L;
    private static final double READABLE = 0.38;
    private static final String CONTAINERS = "textures/gui/container/";
    private static final String TABS = CONTAINERS + "creative_inventory/tabs.png";
    private static final String GUI_ATLAS = "textures/atlas/gui.png";
    private static final Set<String> OTHER = Set.of(CONTAINERS + "bundle.png", CONTAINERS + "stats_icons.png",
            CONTAINERS + "gamemode_switcher.png");
    private static final List<String> BUTTONS = List.of("button", "button_highlighted", "button_disabled", "slider",
            "slider_highlighted", "slider_handle", "slider_handle_highlighted");

    private static final Set<String> WITH_OVERLAYS = Set.of("furnace.png", "blast_furnace.png", "smoker.png",
            "brewing_stand.png", "anvil.png", "smithing.png", "legacy_smithing.png", "grindstone.png",
            "cartography_table.png");
    /** The same pictures where they are sprites. */
    private static final List<String> OVERLAYS = List.of("furnace/burn_progress", "furnace/lit_progress",
            "blast_furnace/burn_progress", "blast_furnace/lit_progress", "smoker/burn_progress", "smoker/lit_progress",
            "brewing_stand/brew_progress", "brewing_stand/bubbles", "anvil/error", "smithing/error", "grindstone/error",
            "cartography_table/error", "villager/out_of_stock", "villager/trade_arrow",
            "villager/trade_arrow_out_of_stock");
    private static final String TOOLTIP_BACKGROUND = "tooltip/background";
    private static final String TOOLTIP_FRAME = "tooltip/frame";

    private enum State { PLAIN, REPAINTED }

    /** What has been done to each texture since the last change. */
    private static final Map<String, State> DONE = new HashMap<>();
    /** Textures that hold our pixels now, to put back when the setting is turned off. */
    private static final Map<String, Boolean> OURS = new HashMap<>();
    private static boolean busy;
    private static Object atlasDone;
    private static boolean atlasOurs;
    private static boolean tooltipAtlasOurs;
    private static long containerDrawn = System.nanoTime() - LABELS_FOLLOW - 1;

    private VanillaRestyle() {
    }

    /** The theme, the look or the resource packs have changed. */
    static void changed() {
        DONE.clear();
        atlasDone = null;
    }

    private static boolean on() {
        Appearance look = AppearanceStore.get();
        return look.restyleVanilla() && !look.vanilla();
    }

    /** Called before Minecraft looks up a texture to draw. */
    public static void beforeTexture(String namespace, String path) {
        if (busy || !namespace.equals("minecraft") || !path.startsWith("textures/")) {
            return;
        }
        if (path.equals(GUI_ATLAS)) {
            sprites();
            return;
        }
        if (!path.startsWith("textures/gui/") || !ours(path)) {
            return;
        }
        State state = DONE.get(path);
        if (state == null) {
            busy = true;
            try {
                state = repaint(path);
            } finally {
                busy = false;
            }
            DONE.put(path, state);
        }
        if (state == State.REPAINTED && path.startsWith(CONTAINERS)) {
            containerDrawn = System.nanoTime();
        }
    }

    private static boolean ours(String path) {
        return path.startsWith(CONTAINERS) && !OTHER.contains(path) || path.equals("textures/gui/recipe_book.png")
                || path.equals("textures/gui/widgets.png") || path.equals("textures/gui/slider.png");
    }

    /** Older versions keep the moving arrows and flames of a container beside its panel. */
    private static ThemeImage overlays(String path, ThemeImage in) {
        String name = path.substring(path.lastIndexOf('/') + 1);
        if (name.equals("villager2.png")) {
            // Under the arrows is the scroll bar's knob, which is meant to be gray.
            return VanillaArt.overlays(in, 276, 166, 190);
        }
        return WITH_OVERLAYS.contains(name) ? VanillaArt.overlays(in, 176, 166, in.height()) : in;
    }

    private static State repaint(String path) {
        ThemeImage image = null;
        if (on()) {
            try {
                ThemeImage in = Canvases.image("minecraft:" + path);
                image = switch (path) {
                    case "textures/gui/widgets.png" -> widgets(in);
                    case "textures/gui/slider.png" -> slider(in);
                    case TABS -> VanillaArt.recolor(in, look());
                    default -> VanillaArt.container(overlays(path, in), look());
                };
            } catch (IOException | RuntimeException e) {
                LoggerFactory.getLogger("barelycore").warn("Could not restyle {}", path, e);
            }
        }
        if (image != null) {
            PanelTextures.replace(path, image);
            OURS.put(path, true);
            return State.REPAINTED;
        }
        if (OURS.remove(path) != null) {
            PanelTextures.restore(path);
        }
        return State.PLAIN;
    }

    /** Versions that keep buttons in the GUI atlas: written over the sprites in place. */
    private static void sprites() {
        Object atlas = GuiSprites.sprite("widget/button");
        if (atlas == null || atlas == atlasDone || !on() && !atlasOurs) {
            return;
        }
        atlasDone = atlas;
        busy = true;
        try {
            boolean on = on();
            for (String name : BUTTONS) {
                sprite("widget/" + name, on ? in -> button(name, in.width(), in.height()) : in -> in);
            }
            for (String name : OVERLAYS) {
                sprite("container/" + name, on ? in -> VanillaArt.overlays(in, 0, 0, in.height()) : in -> in);
            }
            sprite("container/crafter/disabled_slot", on ? in -> VanillaArt.recolor(in, look()) : in -> in);
            boolean styleTooltip = on && com.itmecasey.barelycore.internal.tooltip.TooltipStyle.shouldStyleFrame(
                    true, false, com.itmecasey.barelycore.api.compat.BarelyCoreMods::isLoaded);
            if (styleTooltip || tooltipAtlasOurs) {
                boolean updated = tooltipSprite(TOOLTIP_BACKGROUND,
                        styleTooltip ? VanillaRestyle::tooltipBackground : in -> in);
                updated |= tooltipSprite(TOOLTIP_FRAME,
                        styleTooltip ? VanillaRestyle::tooltipFrame : in -> in);
                tooltipAtlasOurs = styleTooltip && updated;
            }
            for (String side : List.of("top", "bottom")) {
                for (String state : List.of("selected", "unselected")) {
                    for (int i = 1; i <= 7; i++) {
                        sprite("container/creative_inventory/tab_" + side + "_" + state + "_" + i,
                                on ? in -> VanillaArt.recolor(in, look()) : in -> in);
                    }
                }
            }
            atlasOurs = on;
        } finally {
            busy = false;
        }
    }

    private interface Paint {
        ThemeImage paint(ThemeImage in);
    }

    private static boolean tooltipSprite(String name, Paint paint) {
        Object sprite = GuiSprites.sprite(name);
        if (sprite == null) {
            return false;
        }
        try {
            ThemeImage source = Canvases.image("minecraft:textures/gui/sprites/" + name + ".png");
            GuiSprites.write(sprite, paint.paint(source));
            return true;
        } catch (IOException ignored) {
            // MC 1.21.1 and earlier do not have tooltip/background or tooltip/frame sprites.
            return false;
        } catch (RuntimeException e) {
            LoggerFactory.getLogger("barelycore").warn("Could not restyle {}", name, e);
            return false;
        }
    }

    private static void sprite(String name, Paint paint) {
        Object sprite = GuiSprites.sprite(name);
        if (sprite == null) {
            return;
        }
        try {
            GuiSprites.write(sprite, paint.paint(Canvases.image("minecraft:textures/gui/sprites/" + name + ".png")));
        } catch (IOException | RuntimeException e) {
            LoggerFactory.getLogger("barelycore").warn("Could not restyle {}", name, e);
        }
    }

    /** The old button sheet, which also holds the hotbar. */
    private static ThemeImage widgets(ThemeImage in) {
        if (in.width() != 256 || in.height() != 256) {
            return null;
        }
        row(in, 46, "button_disabled");
        row(in, 66, "button");
        row(in, 86, "button_highlighted");
        return in;
    }

    private static ThemeImage slider(ThemeImage in) {
        if (in.width() != 256 || in.height() != 256) {
            return null;
        }
        row(in, 0, "slider");
        row(in, 20, "slider_highlighted");
        row(in, 40, "slider_handle");
        row(in, 60, "slider_handle_highlighted");
        return in;
    }

    private static void row(ThemeImage sheet, int top, String name) {
        ThemeImage button = button(name, BUTTON_WIDTH, BUTTON_HEIGHT);
        for (int y = 0; y < BUTTON_HEIGHT; y++) {
            System.arraycopy(button.pixels(), y * BUTTON_WIDTH, sheet.pixels(), (top + y) * sheet.width(), BUTTON_WIDTH);
        }
    }

    private static ThemeImage button(String name, int width, int height) {
        boolean track = name.equals("slider") || name.equals("slider_highlighted");
        boolean hovered = name.endsWith("_highlighted");
        ThemeImage out = track ? ThemeArt.fieldImage(width, height) : ThemeArt.buttonImage(width, height, hovered);
        double brightest = name.equals("button_disabled") ? READABLE / 2 : hovered ? READABLE * 1.2 : READABLE;
        return name.startsWith("slider_handle") ? out : VanillaArt.forWhiteText(out, brightest);
    }

    /**
     * Repaints the vanilla tooltip background sprite using the active theme's panel interior
     * (without the theme's horizontal corner trim lines, which MC's 9-slice draws inside the bottom text area).
     */
    private static ThemeImage tooltipBackground(ThemeImage in) {
        int[] box = opaqueBounds(in);
        int x0 = box[0], y0 = box[1], x1 = box[2], y1 = box[3];
        int bw = x1 - x0 + 1;
        int bh = y1 - y0 + 1;
        Theme theme = ThemeStore.current();
        Appearance look = AppearanceStore.get();
        int clamped = Math.max(0, Math.min(100, look.opacity()));
        int targetAlpha = 0xD8 + (int) Math.round((0xFF - 0xD8) * (clamped / 100.0));
        // Sample the active theme's panel texture strictly inside its middle (no top/bottom/corner trim lines).
        int sampleW = Math.max(8, bw);
        int sampleH = Math.max(8, bh);
        ThemeImage panel = ThemeArt.panelImage(sampleW + 16, sampleH + 16);
        int border = 0xFF000000 | (theme.color(Color.BORDER) & 0xFFFFFF);
        ThemeImage out = ThemeImage.blank(in.width(), in.height());
        for (int y = 0; y < bh; y++) {
            for (int x = 0; x < bw; x++) {
                boolean isEdge = x == 0 || x == bw - 1 || y == 0 || y == bh - 1;
                if (isEdge) {
                    out.pixels()[(y0 + y) * in.width() + (x0 + x)] = border;
                } else {
                    int pixel = panel.pixels()[(y + 8) * (sampleW + 16) + (x + 8)];
                    int a = (((pixel >>> 24) & 0xFF) * targetAlpha) / 255;
                    out.pixels()[(y0 + y) * in.width() + (x0 + x)] = (a << 24) | (pixel & 0xFFFFFF);
                }
            }
        }
        return out;
    }

    /**
     * Clears the vanilla tooltip frame sprite so MC's 9-slice frame does not cut a misplaced bar across the text;
     * the theme's own border and corners are drawn as part of {@link #tooltipBackground}.
     */
    private static ThemeImage tooltipFrame(ThemeImage in) {
        return ThemeImage.blank(in.width(), in.height());
    }

    /** Finds the tight bounding box {@code [minX, minY, maxX, maxY]} of non-transparent pixels in a sprite. */
    private static int[] opaqueBounds(ThemeImage in) {
        int minX = in.width(), minY = in.height(), maxX = -1, maxY = -1;
        for (int y = 0; y < in.height(); y++) {
            for (int x = 0; x < in.width(); x++) {
                if (((in.pixels()[y * in.width() + x] >>> 24) & 0xFF) != 0) {
                    if (x < minX) minX = x;
                    if (x > maxX) maxX = x;
                    if (y < minY) minY = y;
                    if (y > maxY) maxY = y;
                }
            }
        }
        if (maxX < minX || maxY < minY) {
            return new int[]{0, 0, in.width() - 1, in.height() - 1};
        }
        return new int[]{minX, minY, maxX, maxY};
    }

    private static VanillaArt.Look look() {
        Theme theme = ThemeStore.current();
        return new VanillaArt.Look() {
            @Override
            public ThemeImage panel(int width, int height) {
                return ThemeArt.panelImage(width, height);
            }

            @Override
            public ThemeImage slot() {
                return ThemeArt.slotImage();
            }

            @Override
            public ThemeImage field(int width, int height) {
                return ThemeArt.fieldImage(width, height);
            }

            @Override
            public int panelColor() {
                return theme.color(Color.PANEL);
            }

            @Override
            public int slotColor() {
                return theme.color(Color.SLOT);
            }

            @Override
            public int edgeColor() {
                return theme.color(Color.SLOT_BORDER);
            }

            @Override
            public int markColor() {
                return theme.color(Color.TEXT_MUTED);
            }
        };
    }

    /** Vanilla's dark gray labels in the theme's text color, while a repainted container is being drawn. */
    public static int textColor(int color) {
        if ((color & 0xFFFFFF) != LABEL || System.nanoTime() - containerDrawn > LABELS_FOLLOW || !on()) {
            return color;
        }
        return color & 0xFF000000 | ThemeStore.current().color(Color.TEXT) & 0xFFFFFF;
    }

    /** For the development check: whether a texture holds the theme now. */
    public static boolean repainted(String path) {
        return OURS.containsKey(path) || path.equals(GUI_ATLAS) && atlasOurs;
    }
}
