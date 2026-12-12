package com.itmecasey.barelycore.api.layout;

/** A rectangle in GUI pixels. */
public record Rect(int x, int y, int width, int height) {
    public int right() {
        return x + width;
    }

    public int bottom() {
        return y + height;
    }

    public boolean contains(double px, double py) {
        return px >= x && py >= y && px < right() && py < bottom();
    }

    public boolean overlaps(Rect other) {
        return x < other.right() && other.x < right() && y < other.bottom() && other.y < bottom();
    }

    public Rect move(int dx, int dy) {
        return new Rect(x + dx, y + dy, width, height);
    }
}
