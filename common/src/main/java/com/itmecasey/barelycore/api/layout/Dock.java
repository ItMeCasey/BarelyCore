package com.itmecasey.barelycore.api.layout;

/** Where a side panel's toggle button and window go beside a screen: left of it, or right when there is no room. */
public record Dock(boolean left, int toggleX, int windowX) {
    /**
     * @param panelLeft   the screen panel's left edge
     * @param panelWidth  the screen panel's width
     * @param rightExtra  pixels already used beyond the panel's right edge, such as an upgrade strip
     * @param windowWidth the side window's width
     * @param toggle      the side of the square toggle button
     */
    public static Dock beside(int panelLeft, int panelWidth, int rightExtra, int windowWidth, int toggle) {
        if (panelLeft >= windowWidth + toggle) {
            int toggleX = panelLeft - toggle;
            return new Dock(true, toggleX, toggleX - windowWidth);
        }
        int toggleX = panelLeft + panelWidth + rightExtra;
        return new Dock(false, toggleX, toggleX + toggle);
    }
}
