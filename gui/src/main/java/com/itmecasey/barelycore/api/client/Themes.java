package com.itmecasey.barelycore.api.client;

import com.itmecasey.barelycore.api.theme.Theme;
import com.itmecasey.barelycore.internal.ThemeStore;
import java.util.List;
import net.minecraft.network.chat.Component;

/** The theme every Barely mod draws with: one setting per player. */
public final class Themes {
    private Themes() {
    }

    public static Theme current() {
        return ThemeStore.current();
    }

    /** The built-in themes, in the order the theme button cycles through them. */
    public static List<Theme> all() {
        return List.of(Theme.LIGHT, Theme.MEDIUM, Theme.DARK);
    }

    /** Selects and saves a theme by id; unknown ids select the light theme. */
    public static void select(String id) {
        ThemeStore.select(id);
    }

    /** Selects the next built-in theme. */
    public static void cycle() {
        ThemeStore.cycle();
    }

    public static Component name(Theme theme) {
        return Component.translatable("gui.barelycore.theme." + theme.id());
    }
}
