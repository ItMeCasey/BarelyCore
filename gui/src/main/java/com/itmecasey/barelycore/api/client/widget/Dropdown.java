package com.itmecasey.barelycore.api.client.widget;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.CoreWidget;
import com.itmecasey.barelycore.api.client.MouseKey;
import com.itmecasey.barelycore.api.client.Panels;
import com.itmecasey.barelycore.api.layout.Rect;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import com.itmecasey.barelycore.internal.ThemeArt;
import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** Shows the chosen option; a click opens the list of them under it. */
public class Dropdown extends CoreWidget implements Popup, ExtraArea {
    public static final int HEIGHT = 12;

    private final List<Component> options;
    private final IntSupplier selected;
    private final IntConsumer pick;
    private boolean open;
    private Scroller scroller;
    private int rows;

    public Dropdown(int x, int y, int width, List<Component> options, IntSupplier selected, IntConsumer pick,
                    Component name) {
        super(x, y, width, HEIGHT, name);
        this.options = List.copyOf(options);
        this.selected = selected;
        this.pick = pick;
    }

    /** The options that fit under the box; the wheel shows the rest. */
    private int shown() {
        int room = (Minecraft.getInstance().getWindow().getGuiScaledHeight() - getY() - HEIGHT - 2) / HEIGHT;
        return Math.max(1, Math.min(options.size(), room));
    }

    private Rect list() {
        return new Rect(getX(), getY() + HEIGHT, width, shown() * HEIGHT + 2);
    }

    private Scroller scroller() {
        int shown = shown();
        if (scroller == null || rows != shown) {
            scroller = new Scroller(options::size, shown, 1);
            rows = shown;
            scroller.to(selected.getAsInt() - shown / 2);
        }
        return scroller;
    }

    @Override
    public void scrollPopup(double amount) {
        scroller().wheel(amount);
    }

    @Override
    public boolean isOpen() {
        return open;
    }

    @Override
    public void close() {
        open = false;
    }

    @Override
    public List<Rect> areas() {
        return open ? List.of(list()) : List.of();
    }

    @Override
    protected void draw(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        int x = getX();
        int y = getY();
        if (!ThemeArt.control(canvas, "dropdown", x, y, width, height, isHovered(), open)) {
            Panels.button(canvas, x, y, width, height, isHovered(), open);
        }
        int now = selected.getAsInt();
        if (now >= 0 && now < options.size()) {
            canvas.enableScissor(x + 1, y, x + width - 11, y + height);
            canvas.text(options.get(now), x + 4, y + 2, canvas.color(Color.TEXT));
            canvas.disableScissor();
        }
        // A small triangle that points down.
        for (int row = 0; row < 3; row++) {
            canvas.fill(x + width - 10 + row, y + 5 + row, x + width - 4 - row, y + 6 + row, canvas.color(Color.TEXT));
        }
    }

    @Override
    public void drawPopup(Canvas canvas, int mouseX, int mouseY) {
        Rect list = list();
        Panels.popup(canvas, list.x(), list.y(), list.width(), list.height());
        int first = scroller().value();
        for (int i = first; i < first + rows; i++) {
            int y = list.y() + 1 + (i - first) * HEIGHT;
            if (list.contains(mouseX, mouseY) && mouseY >= y && mouseY < y + HEIGHT) {
                canvas.fill(list.x() + 1, y, list.right() - 1, y + HEIGHT, canvas.color(Color.HOVER));
            }
            canvas.enableScissor(list.x() + 1, y, list.right() - 1, y + HEIGHT);
            canvas.text(options.get(i), list.x() + 4, y + 2,
                    canvas.color(i == selected.getAsInt() ? Color.ACCENT : Color.TEXT));
            canvas.disableScissor();
        }
        scroller().draw(canvas, list.right() - 1 - Scroller.WIDTH, list.y() + 1, list.height() - 2);
    }

    @Override
    public void clickPopup(double x, double y, MouseKey key) {
        Rect list = list();
        if (key == MouseKey.LEFT && list.contains(x, y)) {
            int index = (int) (y - list.y() - 1) / HEIGHT + scroller().value();
            if (index >= 0 && index < options.size()) {
                pick.accept(index);
            }
        }
        open = false;
    }

    @Override
    protected boolean click(double x, double y, MouseKey key) {
        if (key != MouseKey.LEFT) {
            return false;
        }
        scroller = null;
        open = true;
        return true;
    }
}
