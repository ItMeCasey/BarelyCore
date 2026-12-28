package com.itmecasey.barelycore.api.client.widget;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.CoreWidget;
import com.itmecasey.barelycore.api.client.MouseKey;
import com.itmecasey.barelycore.api.client.Panels;
import com.itmecasey.barelycore.api.gui.GuiMath;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Rows of items with their counts and a scroll bar, such as a storage terminal shows. It scrolls by whole rows. */
public class ItemGrid extends CoreWidget implements HoverInfo {
    private static final int CELL = Panels.SLOT;
    private static final int GAP = 2;

    public record Entry(ItemStack stack, long count) {
    }

    /** A click on the grid: the entry's index, or -1 for an empty cell (to put something in). */
    public interface Click {
        void on(int index, MouseKey key);
    }

    private final int columns;
    private final int rows;
    private final Supplier<List<Entry>> entries;
    private final Click press;
    private final Scroller scroller;
    private boolean dragging;

    public ItemGrid(int x, int y, int columns, int rows, Supplier<List<Entry>> entries, Click press) {
        super(x, y, columns * CELL + GAP + Scroller.WIDTH, rows * CELL, Component.translatable("gui.barelycore.items"));
        this.columns = columns;
        this.rows = rows;
        this.entries = entries;
        this.press = press;
        this.scroller = new Scroller(() -> (entries.get().size() + columns - 1) / columns, rows, 1);
    }

    /** The number of rows scrolled past. */
    public int scrolled() {
        return scroller.value();
    }

    private int barLeft() {
        return getX() + columns * CELL + GAP;
    }

    public void scrollTo(int row) {
        scroller.to(row);
    }

    /** The entry under the pointer, or null. */
    public Entry hovered(double x, double y) {
        int cell = cell(x, y);
        int index = scroller.value() * columns + cell;
        List<Entry> all = entries.get();
        return cell < 0 || index >= all.size() ? null : all.get(index);
    }

    /** What goes over an item, such as its count. {@code x} and {@code y} are the cell's corner. */
    protected void drawOver(Canvas canvas, Entry entry, int x, int y) {
        if (entry.count() != 1) {
            canvas.smallText(Component.literal(GuiMath.compact(entry.count())), x + 17, y + 17, 0xFFFFFFFF);
        }
    }

    /** The lines shown while the pointer is on an item. */
    protected List<Component> tooltip(Entry entry) {
        return List.of(entry.stack().getHoverName(), Component.literal(String.format("%,d", entry.count())));
    }

    /** The cell under the pointer, counted from the first one shown, or -1. */
    private int cell(double x, double y) {
        if (!isMouseOver(x, y) || x >= getX() + columns * CELL) {
            return -1;
        }
        return (int) (y - getY()) / CELL * columns + (int) (x - getX()) / CELL;
    }

    @Override
    protected void draw(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        List<Entry> all = entries.get();
        int first = scroller.value() * columns;
        int hovered = cell(mouseX, mouseY);
        for (int i = 0; i < columns * rows; i++) {
            int x = getX() + i % columns * CELL;
            int y = getY() + i / columns * CELL;
            Panels.slot(canvas, x, y);
            if (first + i < all.size()) {
                canvas.fakeItem(all.get(first + i).stack(), x + 1, y + 1);
            }
        }
        // Counts and the highlight go over the items.
        canvas.nextLayer();
        for (int i = 0; i < columns * rows; i++) {
            int x = getX() + i % columns * CELL;
            int y = getY() + i / columns * CELL;
            if (i == hovered) {
                canvas.fill(x + 1, y + 1, x + 17, y + 17, canvas.color(Color.HOVER));
            }
            if (first + i < all.size()) {
                drawOver(canvas, all.get(first + i), x, y);
            }
        }
        scroller.draw(canvas, barLeft(), getY(), height);
    }

    @Override
    protected boolean click(double x, double y, MouseKey key) {
        if (x >= barLeft()) {
            if (key != MouseKey.LEFT) {
                return false;
            }
            dragging = true;
            scroller.grab(y, getY(), height);
            return true;
        }
        int cell = cell(x, y);
        if (cell < 0 || (key != MouseKey.LEFT && key != MouseKey.RIGHT)) {
            return false;
        }
        int index = scroller.value() * columns + cell;
        press.on(index < entries.get().size() ? index : -1, key);
        return true;
    }

    @Override
    protected void drag(double x, double y) {
        if (dragging) {
            scroller.drag(y, getY(), height);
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

    @Override
    public List<Component> tooltip(int mouseX, int mouseY) {
        Entry entry = hovered(mouseX, mouseY);
        return entry == null ? List.of() : tooltip(entry);
    }
}
