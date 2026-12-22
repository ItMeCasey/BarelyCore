package com.itmecasey.barelycore.api.client.widget;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.CoreWidget;
import com.itmecasey.barelycore.api.client.MouseKey;
import com.itmecasey.barelycore.api.client.Panels;
import com.itmecasey.barelycore.api.gui.Glyph;
import com.itmecasey.barelycore.api.layout.Dock;
import com.itmecasey.barelycore.api.layout.Rect;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;

/**
 * A window docked beside a screen, opened and closed by a square glyph button. What is inside comes from a
 * {@link Content}, which draws and takes clicks in window coordinates.
 */
public class SidePanel extends CoreWidget implements HoverInfo, ExtraArea {
    public static final int TOGGLE = 12;

    /** The inside of a side panel. Coordinates are relative to the window's top left corner. */
    public interface Content {
        int width();

        int height();

        void draw(Canvas canvas, int left, int top, int mouseX, int mouseY);

        default boolean click(double x, double y, MouseKey key) {
            return false;
        }

        default List<Component> tooltip(int x, int y) {
            return List.of();
        }
    }

    private final Content content;
    private final Glyph glyph;
    private final Component name;
    private int toggleX;
    private int toggleY;
    private int windowX;
    private int windowY;
    private boolean open;

    /**
     * Use {@link Dock#beside} to work out where the panel goes. A screen made from the library's base class makes one
     * for its {@code settings()}, with the button at the left end of the title bar.
     */
    public SidePanel(Dock dock, int y, int windowY, Glyph glyph, Component name, Content content) {
        super(Math.min(dock.toggleX(), dock.windowX()), y, TOGGLE + content.width(),
                Math.max(TOGGLE, content.height()), name);
        this.content = content;
        this.glyph = glyph;
        this.name = name;
        this.toggleX = dock.toggleX();
        this.toggleY = y;
        this.windowX = dock.windowX();
        this.windowY = windowY;
    }

    public int contentWidth() {
        return content.width();
    }

    /** Moves the button and the window, for a screen that has moved. */
    public void place(Dock dock, int buttonY, int newWindowY) {
        toggleX = dock.toggleX();
        toggleY = buttonY;
        windowX = dock.windowX();
        windowY = newWindowY;
        setX(Math.min(toggleX, windowX));
        setY(buttonY);
    }

    public boolean isOpen() {
        return open;
    }

    public void setOpen(boolean open) {
        this.open = open;
    }

    public Rect toggleArea() {
        return new Rect(toggleX, toggleY, TOGGLE, TOGGLE);
    }

    public Rect windowArea() {
        return new Rect(windowX, windowY, content.width(), content.height());
    }

    @Override
    public List<Rect> areas() {
        if (!visible) {
            return List.of();
        }
        List<Rect> areas = new ArrayList<>();
        areas.add(toggleArea());
        if (open) {
            areas.add(windowArea());
        }
        return areas;
    }

    @Override
    public boolean isMouseOver(double x, double y) {
        return active && areas().stream().anyMatch(area -> area.contains(x, y));
    }

    @Override
    protected void draw(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        Rect toggle = toggleArea();
        Panels.button(canvas, toggle.x(), toggle.y(), TOGGLE, TOGGLE, toggle.contains(mouseX, mouseY), open);
        canvas.glyphIn(glyph, toggle.x(), toggle.y(), TOGGLE, TOGGLE, canvas.color(open ? Color.ACCENT : Color.TEXT));
        if (open) {
            Rect window = windowArea();
            Panels.panel(canvas, window.x(), window.y(), window.width(), window.height());
            content.draw(canvas, window.x(), window.y(), mouseX, mouseY);
        }
    }

    @Override
    protected boolean click(double x, double y, MouseKey key) {
        if (toggleArea().contains(x, y)) {
            if (key != MouseKey.LEFT) {
                return false;
            }
            open = !open;
            return true;
        }
        // A click anywhere else in the window is the window's, whether or not the content uses it.
        content.click(x - windowX, y - windowY, key);
        return true;
    }

    @Override
    public List<Component> tooltip(int mouseX, int mouseY) {
        if (toggleArea().contains(mouseX, mouseY)) {
            return List.of(name);
        }
        if (open && windowArea().contains(mouseX, mouseY)) {
            return content.tooltip(mouseX - windowX, mouseY - windowY);
        }
        return List.of();
    }
}
