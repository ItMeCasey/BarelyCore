package com.itmecasey.barelycore.api.layout;

import java.util.ArrayList;
import java.util.List;

/**
 * The geometry of a glyph-only side-config window, in pixels from its top left corner: a row of square tabs, an unfolded
 * cube (top above front; left, front and right in a row; bottom below front and back below right), the All Off, Copy and
 * Reset buttons, and under them the Auto Import and Auto Export switches.
 */
public final class GlyphSidePanelLayout {
    public static final int WIDTH = 68;
    public static final int HEIGHT = 96;
    /** The side of the square button that opens and closes the window. */
    public static final int TOGGLE = 12;
    /** Distance between two faces of the cube; each face box is one pixel smaller. */
    public static final int CELL = 13;
    /** The side of a face box. */
    public static final int FACE = CELL - 1;
    /** The side of the three square buttons under the cube. */
    public static final int BUTTON = 12;
    /**
     * The largest a tab may be. Five tabs share the width at exactly this size; with fewer the
     * tabs keep this size and sit in the middle, so the cube and buttons still fit the window.
     */
    public static final int MAX_TAB = 12;

    /** What a point on the window is over. */
    public enum Part {
        NOTHING, TAB, FACE, ALL_OFF, COPY_TO_ALL, RESET, AUTO_IMPORT, AUTO_EXPORT
    }

    /** The part under a point and its index (the tab number or {@link FaceLabel} ordinal, otherwise 0). */
    public record Hit(Part part, int index) {
        public static final Hit NOTHING = new Hit(Part.NOTHING, 0);
    }

    private static final int PADDING = 4;
    private static final int TAB_Y = 4;
    private static final int CUBE_GAP = 4;
    private static final int BUTTON_GAP = 4;
    private static final int BUTTON_PITCH = 16;

    /** The side of the window that has only the six faces. */
    private static final int SIDES_SIZE = 3 * CELL - 1 + 2 * 5;

    private final int tabCount;
    private final int tabSize;
    private final boolean sidesOnly;

    /** A window with one tab for each of {@code tabCount} resources. */
    public GlyphSidePanelLayout(int tabCount) {
        this(Math.max(1, tabCount), false);
    }

    private GlyphSidePanelLayout(int tabCount, boolean sidesOnly) {
        this.tabCount = tabCount;
        this.tabSize = sidesOnly ? 0 : Math.min(MAX_TAB, (WIDTH - 2 * PADDING) / tabCount);
        this.sidesOnly = sidesOnly;
    }

    /** A smaller window with the six faces and nothing else. */
    public static GlyphSidePanelLayout sidesOnly() {
        return new GlyphSidePanelLayout(0, true);
    }

    public int width() {
        return sidesOnly ? SIDES_SIZE : WIDTH;
    }

    public int height() {
        return sidesOnly ? SIDES_SIZE : HEIGHT;
    }

    public int tabCount() {
        return tabCount;
    }

    /** The side of every tab. */
    public int tabSize() {
        return tabSize;
    }

    /** The square tab for a resource number; the row of tabs is centered. */
    public Rect tab(int index) {
        int left = (WIDTH - tabCount * tabSize) / 2;
        return new Rect(left + index * tabSize, TAB_Y, tabSize, tabSize);
    }

    /** Left edge of the cube's three columns. */
    public int cubeX() {
        return (width() - 2 * CELL - FACE) / 2;
    }

    /** Top edge of the cube, a little below the tabs. */
    public int cubeY() {
        return sidesOnly ? (SIDES_SIZE - 2 * CELL - FACE) / 2 : TAB_Y + tabSize + CUBE_GAP;
    }

    /** The column of a face in the unfolded cube, 0 to 2. */
    public static int column(FaceLabel label) {
        return switch (label) {
            case LEFT -> 0;
            case RIGHT, BACK -> 2;
            default -> 1;
        };
    }

    /** The row of a face in the unfolded cube, 0 to 2. Back sits under right, next to bottom. */
    public static int row(FaceLabel label) {
        return switch (label) {
            case TOP -> 0;
            case BOTTOM, BACK -> 2;
            default -> 1;
        };
    }

    /** The box of a face. */
    public Rect face(FaceLabel label) {
        return new Rect(cubeX() + column(label) * CELL, cubeY() + row(label) * CELL, FACE, FACE);
    }

    /** The "All Off" button. */
    public Rect allOffButton() {
        return button(0);
    }

    /** The "Copy to all faces" button. */
    public Rect copyButton() {
        return button(1);
    }

    /** The "Reset" button. */
    public Rect resetButton() {
        return button(2);
    }

    /** The Auto Import switch, left of the middle on the bottom row. */
    public Rect autoImportButton() {
        return switchButton(0);
    }

    /** The Auto Export switch, right of the middle on the bottom row. */
    public Rect autoExportButton() {
        return switchButton(1);
    }

    private Rect button(int index) {
        int rowWidth = 2 * BUTTON_PITCH + BUTTON;
        int y = cubeY() + 3 * CELL + BUTTON_GAP;
        return new Rect((WIDTH - rowWidth) / 2 + index * BUTTON_PITCH, y, BUTTON, BUTTON);
    }

    /** The bottom row has two buttons, centered under the three above. */
    private Rect switchButton(int index) {
        int rowWidth = BUTTON_PITCH + BUTTON;
        int y = cubeY() + 3 * CELL + BUTTON_GAP + BUTTON_PITCH;
        return new Rect((WIDTH - rowWidth) / 2 + index * BUTTON_PITCH, y, BUTTON, BUTTON);
    }

    /** Every clickable rectangle, for checks. */
    public List<Rect> clickable() {
        List<Rect> all = new ArrayList<>();
        for (int i = 0; i < tabCount; i++) {
            all.add(tab(i));
        }
        for (FaceLabel label : FaceLabel.values()) {
            all.add(face(label));
        }
        if (sidesOnly) {
            return all;
        }
        all.add(allOffButton());
        all.add(copyButton());
        all.add(resetButton());
        all.add(autoImportButton());
        all.add(autoExportButton());
        return all;
    }

    /** What is at a point given in window pixels. */
    public Hit hit(double x, double y) {
        for (int i = 0; i < tabCount; i++) {
            if (tab(i).contains(x, y)) {
                return new Hit(Part.TAB, i);
            }
        }
        for (FaceLabel label : FaceLabel.values()) {
            if (face(label).contains(x, y)) {
                return new Hit(Part.FACE, label.ordinal());
            }
        }
        if (sidesOnly) {
            return Hit.NOTHING;
        }
        if (allOffButton().contains(x, y)) {
            return new Hit(Part.ALL_OFF, 0);
        }
        if (copyButton().contains(x, y)) {
            return new Hit(Part.COPY_TO_ALL, 0);
        }
        if (resetButton().contains(x, y)) {
            return new Hit(Part.RESET, 0);
        }
        if (autoImportButton().contains(x, y)) {
            return new Hit(Part.AUTO_IMPORT, 0);
        }
        if (autoExportButton().contains(x, y)) {
            return new Hit(Part.AUTO_EXPORT, 0);
        }
        return Hit.NOTHING;
    }
}
