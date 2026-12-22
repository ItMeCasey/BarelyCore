package com.itmecasey.barelycore.internal.theme;

import java.util.Arrays;

/** ARGB pixels, row by row. */
public record ThemeImage(int width, int height, int[] pixels) {
    public static ThemeImage blank(int width, int height) {
        return new ThemeImage(width, height, new int[width * height]);
    }

    public static ThemeImage filled(int width, int height, int argb) {
        ThemeImage image = blank(width, height);
        Arrays.fill(image.pixels, argb);
        return image;
    }

    public int at(int x, int y) {
        return pixels[y * width + x];
    }

    /** Puts a picture over this one, blending where it is see-through; what falls outside is cut off. */
    public void put(ThemeImage top, int left, int upper) {
        for (int y = Math.max(0, -upper); y < top.height && upper + y < height; y++) {
            for (int x = Math.max(0, -left); x < top.width && left + x < width; x++) {
                int at = (upper + y) * width + left + x;
                pixels[at] = over(top.at(x, y), pixels[at]);
            }
        }
    }

    static int over(int top, int under) {
        int alpha = top >>> 24;
        int below = under >>> 24;
        if (alpha == 255 || below == 0) {
            return top;
        }
        if (alpha == 0) {
            return under;
        }
        int rest = below * (255 - alpha) / 255;
        int total = alpha + rest;
        int out = total << 24;
        for (int shift = 0; shift <= 16; shift += 8) {
            out |= ((top >> shift & 0xFF) * alpha + (under >> shift & 0xFF) * rest) / total << shift;
        }
        return out;
    }
}
