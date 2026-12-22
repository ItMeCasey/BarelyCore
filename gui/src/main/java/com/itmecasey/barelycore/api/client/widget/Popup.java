package com.itmecasey.barelycore.api.client.widget;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.MouseKey;

/**
 * A widget that can open something over the rest of the screen. While it is open the screen draws it last and gives it
 * every click; Escape closes it. For a window with widgets of its own, extend {@link PopupWindow}.
 */
public interface Popup {
    boolean isOpen();

    void close();

    void drawPopup(Canvas canvas, int mouseX, int mouseY);

    void clickPopup(double x, double y, MouseKey key);

    /** The wheel anywhere while it is open; positive is up. */
    default void scrollPopup(double amount) {
    }
}
