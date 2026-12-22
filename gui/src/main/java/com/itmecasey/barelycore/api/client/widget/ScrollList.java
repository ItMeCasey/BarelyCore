package com.itmecasey.barelycore.api.client.widget;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.CoreWidget;
import com.itmecasey.barelycore.api.client.MouseKey;
import com.itmecasey.barelycore.api.client.Panels;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** A scrolling list of rows, each an item and a name, with a draggable scroll bar. */
public class ScrollList extends CoreWidget {
    public static final int ROW = 18;
    public record Entry(ItemStack icon, Component name) {
    }

    private final Supplier<List<Entry>> entries;
    private final IntSupplier selected;
    private final IntConsumer pick;
    /** Counted in pixels. */
    private final Scroller scroller;
    private boolean dragging;

    public ScrollList(int x, int y, int width, int height, Supplier<List<Entry>> entries, IntSupplier selected,
                      IntConsumer pick) {
        super(x, y, width, height, Component.translatable("gui.barelycore.list"));
        this.entries = entries;
        this.selected = selected;
        this.pick = pick;
        this.scroller = new Scroller(() -> entries.get().size() * ROW, height - 2, ROW);
    }

    public int scrolled() {
        return scroller.value();
    }

    private int barLeft() {
        return getX() + width - 1 - Scroller.WIDTH;
    }

    @Override
    protected void draw(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        int x = getX();
        int y = getY();
        int scrolled = scroller.value();
        Panels.field(canvas, x, y, width, height);
        List<Entry> rows = entries.get();
        int right = barLeft();
        canvas.enableScissor(x + 1, y + 1, right, y + height - 1);
        for (int i = 0; i < rows.size(); i++) {
            int rowY = y + 1 + i * ROW - scrolled;
            if (rowY + ROW <= y || rowY >= y + height) {
                continue;
            }
            boolean on = i == selected.getAsInt();
            boolean hovered = isMouseOver(mouseX, mouseY) && mouseX < right && mouseY >= rowY && mouseY < rowY + ROW;
            if (on || hovered) {
                canvas.fill(x + 1, rowY, right, rowY + ROW, canvas.color(on ? Color.BUTTON : Color.HOVER));
            }
            if (on) {
                canvas.fill(x + 1, rowY, x + 3, rowY + ROW, canvas.color(Color.ACCENT));
            }
            canvas.fakeItem(rows.get(i).icon(), x + 5, rowY + 1);
            canvas.text(rows.get(i).name(), x + 25, rowY + 5, canvas.color(on ? Color.ACCENT : Color.TEXT));
        }
        canvas.disableScissor();
        scroller.draw(canvas, right, y + 1, height - 2);
    }

    @Override
    protected boolean click(double x, double y, MouseKey key) {
        if (key != MouseKey.LEFT) {
            return false;
        }
        if (x >= barLeft()) {
            dragging = true;
            scroller.grab(y, getY() + 1, height - 2);
            return true;
        }
        int index = (int) (y - getY() - 1 + scroller.value()) / ROW;
        if (index >= 0 && index < entries.get().size()) {
            pick.accept(index);
        }
        return true;
    }

    @Override
    protected void drag(double x, double y) {
        if (dragging) {
            scroller.drag(y, getY() + 1, height - 2);
        }
    }

    @Override
    protected void release() {
        dragging = false;
        scroller.release();
    }

    @Override
    protected boolean scroll(double amount) {
        scroller.wheel(amount);
        return true;
    }
}
