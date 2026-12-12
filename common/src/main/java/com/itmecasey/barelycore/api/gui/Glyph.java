package com.itmecasey.barelycore.api.gui;

/**
 * A white icon that is drawn {@link #SIZE} GUI pixels square. This library's own icons are cells of one atlas,
 * {@code assets/barelycore/textures/gui/glyphs.png}. Another mod's glyph is a square picture of its own at
 * {@code assets/<namespace>/textures/gui/glyph/<name>.png}.
 */
public record Glyph(String namespace, String name) {
    /** The side of a drawn glyph. It is even, so it sits with equal padding in an even sized button. */
    public static final int SIZE = 8;
    public static final int ATLAS_CELL = 32;
    public static final int ATLAS_COLUMNS = 8;

    // keep first: the constants below use it
    private static Glyph core(String name) {
        return new Glyph("barelycore", name);
    }

    public static final Glyph MENU = core("menu");
    public static final Glyph PLUS = core("plus");
    public static final Glyph MINUS = core("minus");
    public static final Glyph TRASH = core("trash");
    public static final Glyph ARROW_LEFT = core("arrow_left");
    public static final Glyph ARROW_RIGHT = core("arrow_right");
    public static final Glyph ACTION_ALL_OFF = core("action_all_off");
    public static final Glyph ACTION_COPY = core("action_copy");
    public static final Glyph ACTION_RESET = core("action_reset");
    public static final Glyph DIST_FIRST_TO_LAST = core("dist_first_to_last");
    public static final Glyph DIST_LAST_TO_FIRST = core("dist_last_to_first");
    public static final Glyph DIST_RANDOM = core("dist_random");
    public static final Glyph DIST_ROUND_ROBIN = core("dist_round_robin");
    public static final Glyph ENERGY = core("energy");
    public static final Glyph FILTER_BLACKLIST = core("filter_blacklist");
    public static final Glyph FILTER_WHITELIST = core("filter_whitelist");
    public static final Glyph FLUID = core("fluid");
    public static final Glyph GAS = core("gas");
    public static final Glyph ITEMS = core("items");
    public static final Glyph MODE_BLOCKED = core("mode_blocked");
    public static final Glyph MODE_EXPORT = core("mode_export");
    public static final Glyph MODE_IMPORT = core("mode_import");
    public static final Glyph MODE_OFF = core("mode_off");
    public static final Glyph MODE_OPEN = core("mode_open");
    public static final Glyph PRIORITY_DOWN = core("priority_down");
    public static final Glyph PRIORITY_UP = core("priority_up");
    public static final Glyph REDSTONE = core("redstone");
    public static final Glyph TICKS = core("ticks");
    public static final Glyph UPGRADE_CAPACITY = core("upgrade_capacity");
    public static final Glyph UPGRADE_SPEED = core("upgrade_speed");

    /** The names in the atlas, in cell order. */
    public static final java.util.List<String> ATLAS = java.util.List.of("action_all_off", "action_copy", "action_reset", "dist_first_to_last", "dist_last_to_first", "dist_random", "dist_round_robin", "energy", "filter_blacklist", "filter_whitelist", "fluid", "gas", "items", "mode_blocked", "mode_export", "mode_import", "mode_off", "mode_open", "priority_down", "priority_up", "redstone", "ticks", "upgrade_capacity", "upgrade_speed",
            "arrow_left", "arrow_right", "menu", "plus", "minus", "trash");

    /**
     * The color this glyph is always drawn in, or 0 if it takes the caller's. Import, the down arrow into the line, is
     * always blue; export, the up arrow out of it, is always orange.
     */
    public int fixedColor() {
        if (equals(MODE_IMPORT)) {
            return FaceState.IMPORT.firstColor();
        }
        return equals(MODE_EXPORT) ? FaceState.EXPORT.firstColor() : 0;
    }

    /** This glyph's cell in the atlas, or -1 if it is not one of this library's. */
    public int atlasCell() {
        return namespace.equals("barelycore") ? ATLAS.indexOf(name) : -1;
    }
}
