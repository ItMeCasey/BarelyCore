package com.itmecasey.barelycore.api.client.widget;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.CoreWidget;
import com.itmecasey.barelycore.api.client.MouseKey;
import com.itmecasey.barelycore.api.client.Panels;
import com.itmecasey.barelycore.api.gui.Glyph;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import com.itmecasey.barelycore.internal.ThemeArt;
import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import net.minecraft.network.chat.Component;

/** A row of small glyph tabs; the selected one is marked in the accent color. */
public class TabBar extends CoreWidget implements HoverInfo {
    public static final int TAB_WIDTH = 14;
    public static final int HEIGHT = 12;

    public record Tab(Glyph glyph, Component name) {
    }

    private final List<Tab> tabs;
    private final IntSupplier selected;
    private final IntConsumer select;

    public TabBar(int x, int y, int width, List<Tab> tabs, IntSupplier selected, IntConsumer select) {
        super(x, y, width, HEIGHT, Component.translatable("gui.barelycore.tabs"));
        this.tabs = List.copyOf(tabs);
        this.selected = selected;
        this.select = select;
    }

    private int tabAt(double x, double y) {
        if (!isMouseOver(x, y)) {
            return -1;
        }
        int index = (int) (x - getX()) / TAB_WIDTH;
        return index < tabs.size() ? index : -1;
    }

    @Override
    protected void draw(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        int hovered = tabAt(mouseX, mouseY);
        for (int i = 0; i < tabs.size(); i++) {
            int x = getX() + i * TAB_WIDTH;
            boolean on = i == selected.getAsInt();
            if (!ThemeArt.control(canvas, "tab", x, getY(), HEIGHT, HEIGHT, i == hovered, on)) {
                Panels.button(canvas, x, getY(), HEIGHT, HEIGHT, i == hovered, on);
            }
            canvas.glyphIn(tabs.get(i).glyph(), x, getY(), HEIGHT, HEIGHT,
                    canvas.color(on ? Color.ACCENT : Color.TEXT_MUTED));
        }
    }

    @Override
    protected boolean click(double x, double y, MouseKey key) {
        int tab = tabAt(x, y);
        if (tab < 0 || key != MouseKey.LEFT) {
            return false;
        }
        select.accept(tab);
        return true;
    }

    @Override
    public List<Component> tooltip(int mouseX, int mouseY) {
        int tab = tabAt(mouseX, mouseY);
        return tab < 0 ? List.of() : List.of(tabs.get(tab).name());
    }
}
