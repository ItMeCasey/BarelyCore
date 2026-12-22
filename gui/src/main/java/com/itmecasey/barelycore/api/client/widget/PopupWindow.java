package com.itmecasey.barelycore.api.client.widget;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.CoreWidget;
import com.itmecasey.barelycore.api.client.MouseKey;
import com.itmecasey.barelycore.api.client.Panels;
import com.itmecasey.barelycore.api.gui.Glyph;
import com.itmecasey.barelycore.api.layout.Dock;
import com.itmecasey.barelycore.internal.ScreenMover;
import com.itmecasey.barelycore.internal.ThemeArt;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;

/**
 * A window over the screen, for something that needs widgets of its own, such as a preview to confirm. Like every
 * window it has a title, a close button in the top right corner with the color mode button left of it, and is dragged by
 * its title bar; it opens where the player left it.
 *
 * <p>Add it to the screen with {@code addRenderableWidget}, then call {@link #open}. Add its widgets in
 * {@link #initWidgets} with {@link #add} and draw the rest in {@link #drawContents}, both in screen coordinates from
 * {@link #left()} and {@link #top()}. Keep the top 16 pixels free. A widget that is itself a {@link Popup}, such as
 * a {@link Dropdown}, cannot open inside it.
 */
public abstract class PopupWindow extends CoreWidget implements Popup {
    private final int windowWidth;
    private final int windowHeight;
    private final List<AbstractWidget> widgets = new ArrayList<>();
    private boolean open;
    private int left;
    private int top;
    private int screenWidth;
    private int screenHeight;
    private long titleClick;
    private final ScreenMover mover = new ScreenMover(new ScreenMover.Target() {
        @Override
        public int screenWidth() {
            return screenWidth;
        }

        @Override
        public int screenHeight() {
            return screenHeight;
        }

        @Override
        public int left() {
            return left;
        }

        @Override
        public int top() {
            return top;
        }

        @Override
        public int panelWidth() {
            return windowWidth;
        }

        @Override
        public int panelHeight() {
            return windowHeight;
        }

        @Override
        public int rightExtra() {
            return 0;
        }

        @Override
        public void shift(int dx, int dy) {
            left += dx;
            top += dy;
        }

        @Override
        public String key() {
            return PopupWindow.this.getClass().getName();
        }
    });

    protected PopupWindow(int width, int height, Component title) {
        super(0, 0, 0, 0, title);
        this.windowWidth = width;
        this.windowHeight = height;
    }

    /** Add widgets here with {@link #add}. Runs each time the window opens. */
    protected void initWidgets() {
    }

    /** What is not a widget, drawn on the panel and under the widgets. */
    protected void drawContents(Canvas canvas, int mouseX, int mouseY) {
    }

    /** The window was closed, by its button, Escape or {@link #close}. */
    protected void onClosed() {
    }

    protected final <T extends AbstractWidget> T add(T widget) {
        widgets.add(widget);
        mover.track(widget);
        return widget;
    }

    public final int left() {
        return left;
    }

    public final int top() {
        return top;
    }

    public final int windowWidth() {
        return windowWidth;
    }

    public final int windowHeight() {
        return windowHeight;
    }

    public void open() {
        mover.clear();
        widgets.clear();
        readScreenSize();
        left = (screenWidth - windowWidth) / 2;
        top = (screenHeight - windowHeight) / 2;
        mover.restore();
        int headerY = top + 4;
        int closeX = left + windowWidth - GlyphButton.SIZE - 3;
        add(new ThemeButton(closeX - Dock.GAP - GlyphButton.SIZE, headerY, GlyphButton.SIZE));
        add(GlyphButton.plain(closeX, headerY, GlyphButton.SIZE, Glyph.MODE_BLOCKED, () -> false, this::close,
                Component.translatable("gui.barelycore.close")));
        open = true;
        initWidgets();
    }

    private boolean readScreenSize() {
        var window = Minecraft.getInstance().getWindow();
        boolean changed = screenWidth != window.getGuiScaledWidth() || screenHeight != window.getGuiScaledHeight();
        screenWidth = window.getGuiScaledWidth();
        screenHeight = window.getGuiScaledHeight();
        return changed;
    }

    public void moveTo(int x, int y) {
        mover.moveTo(x, y);
    }

    @Override
    public boolean isOpen() {
        return open;
    }

    @Override
    public void close() {
        if (open) {
            open = false;
            mover.release();
            onClosed();
        }
    }

    /** The window's widget at a point, or null. The screen passes clicks, the wheel and keys on to it. */
    public final AbstractWidget widgetAt(double x, double y) {
        for (AbstractWidget widget : widgets) {
            if (widget.isMouseOver(x, y)) {
                return widget;
            }
        }
        return null;
    }

    @Override
    protected void draw(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        // Everything it shows is drawn as a popup.
    }

    @Override
    public void drawPopup(Canvas canvas, int mouseX, int mouseY) {
        if (readScreenSize()) {
            mover.moveTo(left, top);
        }
        canvas.fill(0, 0, screenWidth, screenHeight, 0x90000000);
        Panels.panel(canvas, left, top, windowWidth, windowHeight);
        ThemeArt.title(canvas, getMessage(), left + 8, top + 6);
        drawContents(canvas, mouseX, mouseY);
        for (AbstractWidget widget : widgets) {
            canvas.widget(widget, mouseX, mouseY);
        }
        for (AbstractWidget widget : widgets) {
            if (widget instanceof HoverInfo info) {
                canvas.tooltip(info.tooltip(mouseX, mouseY), mouseX, mouseY);
            }
        }
    }

    /** A click no widget of the window took. */
    @Override
    public void clickPopup(double x, double y, MouseKey key) {
        if (key == MouseKey.LEFT && mover.onTitleBar(x, y)) {
            long now = System.currentTimeMillis();
            boolean twice = now - titleClick < 300;
            titleClick = twice ? 0 : now;
            mover.press(x, y, twice);
        }
    }

    /** The pointer moved with the button held; true while the window is being dragged. */
    public final boolean dragTitle(double x, double y) {
        if (mover.drag(x, y)) {
            titleClick = 0;
            return true;
        }
        return false;
    }

    /** The button was let go; true when that ended a drag. */
    public final boolean releaseTitle() {
        return mover.release();
    }
}
