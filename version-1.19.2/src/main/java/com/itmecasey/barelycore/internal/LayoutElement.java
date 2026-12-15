package com.itmecasey.barelycore.internal;

/** Something a screen can move. */
public interface LayoutElement {
    int getX();

    int getY();

    void setX(int x);

    void setY(int y);
}
