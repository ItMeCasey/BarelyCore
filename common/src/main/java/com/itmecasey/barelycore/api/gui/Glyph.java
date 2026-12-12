package com.itmecasey.barelycore.api.gui;

/**
 * A white 16 by 16 icon at {@code assets/<namespace>/textures/gui/glyph/<name>.png} whose 13 by 13 picture starts one
 * pixel in. It is tinted when drawn.
 */
public record Glyph(String namespace, String name) {
    // keep first: the constants below use it
    private static Glyph core(String name) {
        return new Glyph("barelycore", name);
    }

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
}
