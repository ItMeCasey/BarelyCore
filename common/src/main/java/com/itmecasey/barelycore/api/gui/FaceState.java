package com.itmecasey.barelycore.api.gui;

import java.util.Locale;

/** What one face of a machine does, with the color it is drawn in. */
public enum FaceState {
    UNSET(0xFF77768A, 0xFF77768A),
    IMPORT(0xFF3F7BE0, 0xFF3F7BE0),
    EXPORT(0xFFE98B2E, 0xFFE98B2E),
    /** Drawn split: the first color top left, the second bottom right. */
    BOTH(0xFF3F7BE0, 0xFFE98B2E),
    BLOCKED(0xFFD2433D, 0xFFD2433D);

    private final int first;
    private final int second;

    FaceState(int first, int second) {
        this.first = first;
        this.second = second;
    }

    public int firstColor() {
        return first;
    }

    public int secondColor() {
        return second;
    }

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }
}
