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

    /** The built-in themes plus any custom themes loaded from packs, in cycle order. */
    public static List<Theme> all() {
        return ThemeStore.all();
    }

    /** Selects and saves a theme by id; unknown ids select the light theme. */
    public static void select(String id) {
        ThemeStore.select(id);
    }

    /** Selects the next available theme. */
    public static void cycle() {
        ThemeStore.cycle();
    }

    public static Component name(Theme theme) {
        String custom = ThemeStore.displayName(theme.id());
        return custom != null ? Component.literal(custom) : Component.translatable("gui.barelycore.theme." + theme.id());
    }
}
