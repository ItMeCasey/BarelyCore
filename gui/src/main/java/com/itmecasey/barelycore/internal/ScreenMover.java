package com.itmecasey.barelycore.internal;

import com.itmecasey.barelycore.api.client.widget.SidePanel;
import com.itmecasey.barelycore.api.layout.Dock;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.client.gui.layouts.LayoutElement;

/** Drags a screen's panel by its title, carries its widgets along and remembers where it was left. */
public final class ScreenMover {
    /** Height of the strip at the top of the panel that the player drags the screen by. */
    public static final int TITLE_BAR = 16;

    /** The screen being moved. */
    public interface Target {
        int screenWidth();

        int screenHeight();

        int left();

        int top();

        int panelWidth();

        int panelHeight();

        int rightExtra();

        /** Moves the panel itself; widgets are moved by the mover. */
        void shift(int dx, int dy);

        String key();
    }

    private final Target target;
    /** Everything added to the screen that has a position. */
    private final Set<LayoutElement> placed = new LinkedHashSet<>();
    private boolean moving;
    private double grabX;
    private double grabY;

    public ScreenMover(Target target) {
        this.target = target;
    }

    public void clear() {
        placed.clear();
        moving = false;
    }

    public void untrack(Object widget) {
        placed.remove(widget);
    }

    public void track(Object widget) {
        if (widget instanceof LayoutElement element) {
            placed.add(element);
        }
    }

    private int centeredLeft() {
        return (target.screenWidth() - target.panelWidth()) / 2;
    }

    private int centeredTop() {
        return (target.screenHeight() - target.panelHeight()) / 2;
    }

    /** Keeps the panel, its button column and its right hand strip on the screen. */
    private int clampLeft(int left) {
        int min = SidePanel.TOGGLE + Dock.GAP;
        return Math.max(min, Math.min(left, target.screenWidth() - target.panelWidth() - target.rightExtra()));
    }

    private int clampTop(int top) {
        return Math.max(0, Math.min(top, target.screenHeight() - target.panelHeight()));
    }

    /** Puts the panel where it was left; call before adding widgets. */
    public void restore() {
        int[] offset = PositionStore.offset(target.key());
        if (offset[0] != 0 || offset[1] != 0) {
            target.shift(clampLeft(centeredLeft() + offset[0]) - target.left(),
                    clampTop(centeredTop() + offset[1]) - target.top());
        }
    }

    public void moveTo(int left, int top) {
        int dx = clampLeft(left) - target.left();
        int dy = clampTop(top) - target.top();
        if (dx == 0 && dy == 0) {
            return;
        }
        target.shift(dx, dy);
        for (LayoutElement element : placed) {
            if (element instanceof SidePanel side) {
                Dock dock = Dock.beside(target.left(), target.panelWidth(), target.rightExtra(), side.contentWidth(),
                        SidePanel.TOGGLE);
                Dock moved = new Dock(dock.left(), side.toggleArea().x() + dx, dock.windowX());
                side.place(moved, side.toggleArea().y() + dy, target.top());
            } else {
                element.setX(element.getX() + dx);
                element.setY(element.getY() + dy);
            }
        }
    }

    private void save() {
        PositionStore.save(target.key(), target.left() - centeredLeft(), target.top() - centeredTop());
    }

    public boolean onTitleBar(double x, double y) {
        return x >= target.left() && x < target.left() + target.panelWidth() && y >= target.top()
                && y < target.top() + TITLE_BAR;
    }

    /** A press on the title bar: starts a drag, or on a double click puts the screen back. */
    public void press(double x, double y, boolean doubleClick) {
        if (doubleClick) {
            moveTo(centeredLeft(), centeredTop());
            save();
        } else {
            moving = true;
            grabX = x - target.left();
            grabY = y - target.top();
        }
    }

    public boolean drag(double x, double y) {
        if (moving) {
            moveTo((int) Math.round(x - grabX), (int) Math.round(y - grabY));
        }
        return moving;
    }

    public boolean release() {
        boolean was = moving;
        moving = false;
        if (was) {
            save();
        }
        return was;
    }
}
