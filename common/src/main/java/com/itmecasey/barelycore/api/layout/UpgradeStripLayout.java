package com.itmecasey.barelycore.api.layout;

/**
 * The narrow strip docked to the right edge of a machine screen: a button on top and upgrade slots in a column under it.
 * Positions are in pixels from the top left corner of the screen panel.
 */
public final class UpgradeStripLayout {
    public static final int WIDTH = 26;
    /** How far down a strip made with the constructor starts. Compiled into the mods that use it, so it stays 6. */
    public static final int Y = 6;
    public static final int SLOT = 18;

    private static final int PADDING = 4;
    public static final int BUTTON = 12;
    private static final int SLOTS_TOP = PADDING + BUTTON + PADDING;

    private final int x;
    private final int y;
    private final int slotCount;

    /** The older place, 1 pixel from the panel and 6 down. New screens use {@link #beside}. */
    public UpgradeStripLayout(int panelWidth, int slotCount) {
        this(panelWidth + 1, Y, slotCount);
    }

    private UpgradeStripLayout(int x, int y, int slotCount) {
        this.x = x;
        this.y = y;
        this.slotCount = Math.max(0, slotCount);
    }

    /** A strip level with the top of the panel and {@link Dock#GAP} pixels from its right edge. */
    public static UpgradeStripLayout beside(int panelWidth, int slotCount) {
        return new UpgradeStripLayout(panelWidth + Dock.GAP, 0, slotCount);
    }

    public int slotCount() {
        return slotCount;
    }

    /** The whole strip, frame included. */
    public Rect bounds() {
        return new Rect(x, y, WIDTH, SLOTS_TOP + slotCount * SLOT + PADDING);
    }

    public Rect button() {
        return new Rect(x + (WIDTH - BUTTON) / 2, y + PADDING, BUTTON, BUTTON);
    }

    /** The frame of an upgrade slot; the item sits one pixel inside it. */
    public Rect slot(int index) {
        return new Rect(x + PADDING, y + SLOTS_TOP + index * SLOT, SLOT, SLOT);
    }

    /** The first pixel to the right of the strip. */
    public int right() {
        return x + WIDTH;
    }
}
