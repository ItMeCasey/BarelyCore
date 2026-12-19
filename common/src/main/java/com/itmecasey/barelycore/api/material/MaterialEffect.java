package com.itmecasey.barelycore.api.material;

/**
 * Optional animated overlay baked into a material sprite as a standard Minecraft vertical strip ({@code .png}) with a
 * companion {@code .png.mcmeta} file. Works natively on every loader and Minecraft version without custom renderers.
 */
public enum MaterialEffect {
    NONE(1, 1, false),
    SPARKLE(8, 3, false),
    SPARKS(8, 2, false),
    SHIMMER(8, 2, false),
    PULSE(8, 3, true),
    EMBERS(8, 3, false);

    private final int frames;
    private final int frameTime;
    private final boolean interpolate;

    MaterialEffect(int frames, int frameTime, boolean interpolate) {
        this.frames = frames;
        this.frameTime = frameTime;
        this.interpolate = interpolate;
    }

    /** Whether this effect emits an animated vertical strip and {@code .png.mcmeta} file. */
    public boolean isAnimated() {
        return this != NONE;
    }

    /** Number of frames stacked vertically in the generated PNG. */
    public int frames() {
        return frames;
    }

    /** Minecraft tick duration per frame in {@code .png.mcmeta}. */
    public int frameTime() {
        return frameTime;
    }

    /** Whether {@code .png.mcmeta} enables smooth frame interpolation. */
    public boolean interpolate() {
        return interpolate;
    }
}
