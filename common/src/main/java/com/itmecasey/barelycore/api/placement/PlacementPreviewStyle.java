package com.itmecasey.barelycore.api.placement;

import java.util.Objects;

/**
 * Visual styling for a placement preview: mode, tint/dimming ARGB color (applied to the textured block model in
 * {@link PlacementPreviewMode#TRANSLUCENT_GHOST} mode, or box tint when no {@code BlockState} is supplied),
 * wireframe outline color (ARGB), directional arrow color (ARGB), line width, and whether the directional arrow
 * is drawn at all.
 */
public record PlacementPreviewStyle(PlacementPreviewMode mode, int fillColorArgb, int lineColorArgb,
                                    int arrowColorArgb, float lineWidth, boolean showArrow) {
    /**
     * Default dimmed translucent ghost style: multiplies the real textured block model by {@code 0x88CCCCCC}
     * (~80% brightness, ~53% alpha) with a bright warm cream directional arrow.
     */
    public static final PlacementPreviewStyle DEFAULT_GHOST = new PlacementPreviewStyle(
            PlacementPreviewMode.TRANSLUCENT_GHOST, 0x88CCCCCC, 0xEEFFFFFF, 0xEBFFF5BE, 2.0f, true);

    /** Default crisp connected-silhouette model outline with a bright warm cream directional arrow. */
    public static final PlacementPreviewStyle DEFAULT_OUTLINE = new PlacementPreviewStyle(
            PlacementPreviewMode.OUTLINE, 0x00000000, 0xEEFFFFFF, 0xEBFFF5BE, 2.0f, true);

    public PlacementPreviewStyle {
        Objects.requireNonNull(mode, "mode");
        if (!Float.isFinite(lineWidth) || lineWidth <= 0.0f) {
            throw new IllegalArgumentException("lineWidth must be positive and finite");
        }
    }

    /** Convenience constructor that enables the directional arrow by default. */
    public PlacementPreviewStyle(PlacementPreviewMode mode, int fillColorArgb, int lineColorArgb,
                                 int arrowColorArgb, float lineWidth) {
        this(mode, fillColorArgb, lineColorArgb, arrowColorArgb, lineWidth, true);
    }

    public static PlacementPreviewStyle ghost() {
        return DEFAULT_GHOST;
    }

    public static PlacementPreviewStyle outline() {
        return DEFAULT_OUTLINE;
    }

    public PlacementPreviewStyle withMode(PlacementPreviewMode newMode) {
        return new PlacementPreviewStyle(newMode, fillColorArgb, lineColorArgb, arrowColorArgb, lineWidth, showArrow);
    }

    public PlacementPreviewStyle withFillColor(int argb) {
        return new PlacementPreviewStyle(mode, argb, lineColorArgb, arrowColorArgb, lineWidth, showArrow);
    }

    public PlacementPreviewStyle withLineColor(int argb) {
        return new PlacementPreviewStyle(mode, fillColorArgb, argb, arrowColorArgb, lineWidth, showArrow);
    }

    public PlacementPreviewStyle withArrowColor(int argb) {
        return new PlacementPreviewStyle(mode, fillColorArgb, lineColorArgb, argb, lineWidth, showArrow);
    }

    public PlacementPreviewStyle withLineWidth(float width) {
        return new PlacementPreviewStyle(mode, fillColorArgb, lineColorArgb, arrowColorArgb, width, showArrow);
    }

    /** Returns a copy with the directional arrow shown or hidden entirely. */
    public PlacementPreviewStyle withShowArrow(boolean show) {
        return new PlacementPreviewStyle(mode, fillColorArgb, lineColorArgb, arrowColorArgb, lineWidth, show);
    }

    /** Convenience copy with the directional arrow completely removed. */
    public PlacementPreviewStyle withoutArrow() {
        return withShowArrow(false);
    }
}
