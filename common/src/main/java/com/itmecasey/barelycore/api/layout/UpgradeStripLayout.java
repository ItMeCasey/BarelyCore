package com.itmecasey.barelycore.api.layout;

/**
 * The narrow strip docked to the right edge of a machine screen: a button on top and upgrade slots in a column under it.
 * Positions are in pixels from the top left corner of the screen panel.
 */
public final class UpgradeStripLayout {
    public static final int WIDTH = 26;
    public static final int Y = 6;
    public static final int SLOT = 18;

    private static final int PADDING = 4;
    public static final int BUTTON = 12;
    private static final int SLOTS_TOP = PADDING + BUTTON + PADDING;

    private final int x;
    private final int slotCount;

    public UpgradeStripLayout(int panelWidth, int slotCount) {
        this.x = panelWidth + 1;
        this.slotCount = Math.max(0, slotCount);
    }

    public int slotCount() {
        return slotCount;
    }

    /** The whole strip, frame included. */
    public Rect bounds() {
        return new Rect(x, Y, WIDTH, SLOTS_TOP + slotCount * SLOT + PADDING);
    }

    public Rect button() {
        return new Rect(x + (WIDTH - BUTTON) / 2, Y + PADDING, BUTTON, BUTTON);
    }

    /** The frame of an upgrade slot; the item sits one pixel inside it. */
    public Rect slot(int index) {
        return new Rect(x + PADDING, Y + SLOTS_TOP + index * SLOT, SLOT, SLOT);
    }

    /** The first pixel to the right of the strip. */
    public int right() {
        return x + WIDTH;
    }
}
