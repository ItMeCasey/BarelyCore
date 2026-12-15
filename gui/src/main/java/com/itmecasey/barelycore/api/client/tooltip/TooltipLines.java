package com.itmecasey.barelycore.api.client.tooltip;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/** Helpers for composing consistently styled item tooltip lines. */
public final class TooltipLines {
    private TooltipLines() { }
    public static void detail(Consumer<Component> lines, Component text) { lines.accept(text.copy().withStyle(ChatFormatting.GRAY)); }
    public static void value(Consumer<Component> lines, Component label, Component value) {
        lines.accept(label.copy().withStyle(ChatFormatting.GRAY).append(Component.literal(": ").withStyle(ChatFormatting.DARK_GRAY))
            .append(value.copy().withStyle(ChatFormatting.WHITE)));
    }
    public static List<Component> build(Consumer<Lines> content) {
        Lines lines = new Lines(); content.accept(lines); return List.copyOf(lines.values);
    }
    public static final class Lines {
        private final List<Component> values = new ArrayList<>();
        private Lines() { }
        public Lines detail(Component text) { TooltipLines.detail(values::add, text); return this; }
        public Lines value(Component label, Component value) { TooltipLines.value(values::add, label, value); return this; }
        public Lines add(Component text) { values.add(text); return this; }
    }
}
