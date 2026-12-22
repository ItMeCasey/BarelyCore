package com.itmecasey.barelycore.internal.theme;

/**
 * A texture that fits any size: the borders keep their pixels, and the rest repeats, or stretches with
 * {@code stretch}.
 */
public record ThemePart(String texture, int left, int top, int right, int bottom, boolean stretch) {
    public static ThemePart plain(String texture) {
        return new ThemePart(texture, 0, 0, 0, 0, true);
    }

    public ThemeImage fit(ThemeImage source, int width, int height) {
        ThemeImage out = ThemeImage.blank(width, height);
        int[] columns = line(source.width(), width, left, right);
        int[] rows = line(source.height(), height, top, bottom);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                out.pixels()[y * width + x] = source.at(columns[x], rows[y]);
            }
        }
        return out;
    }

    /** For every pixel along one side, the pixel of the texture it shows. */
    private int[] line(int source, int size, int before, int after) {
        int start = Math.min(before, source - 1);
        int end = Math.min(after, source - 1 - start);
        int middle = source - start - end;
        // Too small for both borders: each keeps its outer part.
        int first = start + end > size ? size * start / (start + end) : start;
        int last = start + end > size ? size - first : end;
        int room = size - first - last;
        int[] out = new int[size];
        for (int i = 0; i < size; i++) {
            if (i < first) {
                out[i] = i;
            } else if (i >= size - last) {
                out[i] = source - (size - i);
            } else {
                int at = i - first;
                out[i] = start + (stretch ? at * middle / room : at % middle);
            }
        }
        return out;
    }
}
