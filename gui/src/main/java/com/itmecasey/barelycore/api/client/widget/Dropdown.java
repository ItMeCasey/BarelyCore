package com.itmecasey.barelycore.api.client.widget;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.CoreWidget;
import com.itmecasey.barelycore.api.client.MouseKey;
import com.itmecasey.barelycore.api.client.Panels;
import com.itmecasey.barelycore.api.layout.Rect;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import net.minecraft.network.chat.Component;

/** Shows the chosen option; a click opens the list of them under it. */
public class Dropdown extends CoreWidget implements Popup, ExtraArea {
    public static final int HEIGHT = 12;

    private final List<Component> options;
    private final IntSupplier selected;
    private final IntConsumer pick;
    private boolean open;

    public Dropdown(int x, int y, int width, List<Component> options, IntSupplier selected, IntConsumer pick,
                    Component name) {
        super(x, y, width, HEIGHT, name);
        this.options = List.copyOf(options);
        this.selected = selected;
        this.pick = pick;
    }

    private Rect list() {
        return new Rect(getX(), getY() + HEIGHT, width, options.size() * HEIGHT + 2);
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
        Panels.button(canvas, x, y, width, height, isHovered(), open);
        int now = selected.getAsInt();
        if (now >= 0 && now < options.size()) {
            canvas.text(options.get(now), x + 4, y + 2, canvas.color(Color.TEXT));
        }
        // A small triangle that points down.
        for (int row = 0; row < 3; row++) {
            canvas.fill(x + width - 10 + row, y + 5 + row, x + width - 4 - row, y + 6 + row, canvas.color(Color.TEXT));
        }
    }

    @Override
    public void drawPopup(Canvas canvas, int mouseX, int mouseY) {
        Rect list = list();
        canvas.fill(list.x(), list.y(), list.right(), list.bottom(), canvas.color(Color.BUTTON));
        for (int i = 0; i < options.size(); i++) {
            int y = list.y() + 1 + i * HEIGHT;
            if (list.contains(mouseX, mouseY) && mouseY >= y && mouseY < y + HEIGHT) {
                canvas.fill(list.x() + 1, y, list.right() - 1, y + HEIGHT, canvas.color(Color.HOVER));
            }
            canvas.text(options.get(i), list.x() + 4, y + 2,
                    canvas.color(i == selected.getAsInt() ? Color.ACCENT : Color.TEXT));
        }
        canvas.outline(list.x(), list.y(), list.width(), list.height(), canvas.color(Color.BORDER));
    }

    @Override
    public void clickPopup(double x, double y, MouseKey key) {
        Rect list = list();
        if (key == MouseKey.LEFT && list.contains(x, y)) {
            int index = (int) (y - list.y() - 1) / HEIGHT;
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
        open = true;
        return true;
    }
}
