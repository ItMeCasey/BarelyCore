package com.itmecasey.barelycore.internal;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.CoreButton;
import com.itmecasey.barelycore.api.client.CoreWidget;
import com.itmecasey.barelycore.api.client.Panels;
import com.itmecasey.barelycore.api.client.widget.HoverInfo;
import com.itmecasey.barelycore.api.config.ConfigEntry;
import com.itmecasey.barelycore.api.gui.Glyph;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import com.itmecasey.barelycore.internal.config.ConfigText;
import java.util.List;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;

/** The parts of the config screen that are not API. */
public final class ConfigWidgets {
    public static final int ROW = 16;
    public static final int RESET = 12;

    /** A section header ({@code header}) or a value ({@code entry}) in a page. */
    public record Row(String header, ConfigEntry entry) {
    }

    private ConfigWidgets() {}

    public static Component label(ConfigEntry entry) {
        String key = entry.translationKey();
        return key != null && Language.getInstance().has(key) ? Component.translatable(key)
                : Component.literal(ConfigText.humanize(entry.name()));
    }

    public static List<Component> tooltip(ConfigEntry entry) {
        String key = entry.translationKey();
        if (key != null && Language.getInstance().has(key + ".tooltip")) {
            return List.of(Component.translatable(key + ".tooltip"));
        }
        if (entry.comment() == null || entry.comment().isBlank()) {
            return List.of();
        }
        return entry.comment().lines().map(line -> (Component) Component.literal(line.strip())).toList();
    }

    /** The name of one value, with the value's comment as its tooltip. */
    public static final class RowLabel extends CoreWidget implements HoverInfo {
        private final ConfigEntry entry;
        private final boolean draws;

        public RowLabel(int x, int y, int width, ConfigEntry entry, boolean draws) {
            super(x, y, width, ROW - 4, label(entry));
            this.entry = entry;
            this.draws = draws;
            this.active = false;
        }

        @Override
        protected void draw(Canvas canvas, int mouseX, int mouseY, float partialTick) {
            if (draws) {
                canvas.enableScissor(getX(), getY(), getX() + width, getY() + height);
                canvas.text(getMessage(), getX(), getY() + 2,
                        canvas.color(entry.editable() ? Color.TEXT : Color.TEXT_MUTED));
                canvas.disableScissor();
            }
        }

        @Override
        public List<Component> tooltip(int mouseX, int mouseY) {
            boolean over = mouseX >= getX() && mouseX < getX() + width && mouseY >= getY() && mouseY < getY() + height;
            return over ? ConfigWidgets.tooltip(entry) : List.of();
        }
    }

    /** Puts a value back to its default; shown only while it differs. */
    public static final class ResetButton extends CoreButton {
        private final ConfigEntry entry;

        public ResetButton(int x, int y, ConfigEntry entry) {
            super(x, y, RESET, RESET, Component.translatable("gui.barelycore.reset"));
            this.entry = entry;
        }

        public void sync() {
            visible = entry.editable() && !entry.value().equals(entry.defaultValue());
        }

        @Override
        protected void press() {
            entry.reset();
        }

        @Override
        protected void draw(Canvas canvas, int mouseX, int mouseY, float partialTick) {
            Panels.button(canvas, getX(), getY(), width, height, isHovered(), false);
            canvas.glyphIn(Glyph.ACTION_RESET, getX(), getY(), width, height, canvas.color(Color.TEXT));
        }
    }
}
