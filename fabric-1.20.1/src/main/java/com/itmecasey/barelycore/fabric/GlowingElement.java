package com.itmecasey.barelycore.fabric;

/** The block light (0 to 15) a model element was written with. The game itself has no such value on this version. */
public interface GlowingElement {
    int barelycore$glow();

    void barelycore$glow(int light);
}
