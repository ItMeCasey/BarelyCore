package com.itmecasey.barelycore.internal;

/** A widget whose tooltip the screen draws. */
public interface Tooltipped {
    Tooltip tooltip();

    boolean hovering();
}
