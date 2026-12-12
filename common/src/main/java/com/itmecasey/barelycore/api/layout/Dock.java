package com.itmecasey.barelycore.api.layout;

/**
 * Where things go beside a screen. Buttons are in a column left of it, {@link #GAP} pixels away. A side window opens
 * left of that column, or right of the screen when there is no room.
 */
public record Dock(boolean left, int toggleX, int windowX) {
    /** Between the screen, the button column and a window, and between buttons. */
    public static final int GAP = 2;

    /**
     * @param panelLeft   the screen panel's left edge
     * @param panelWidth  the screen panel's width
     * @param rightExtra  pixels already used beyond the panel's right edge, such as an upgrade strip
     * @param windowWidth the side window's width
     * @param toggle      the side of the square toggle button
     */
    public static Dock beside(int panelLeft, int panelWidth, int rightExtra, int windowWidth, int toggle) {
        int toggleX = panelLeft - GAP - toggle;
        if (toggleX - GAP >= windowWidth) {
            return new Dock(true, toggleX, toggleX - GAP - windowWidth);
        }
        return new Dock(false, toggleX, panelLeft + panelWidth + rightExtra + GAP);
    }
}
