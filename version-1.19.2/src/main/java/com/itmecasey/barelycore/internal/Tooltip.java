package com.itmecasey.barelycore.internal;

import net.minecraft.network.chat.Component;

/** A widget's plain tooltip. */
public record Tooltip(Component text) {
    public static Tooltip create(Component text) {
        return new Tooltip(text);
    }
}
