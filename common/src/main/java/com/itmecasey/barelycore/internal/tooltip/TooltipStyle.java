package com.itmecasey.barelycore.internal.tooltip;

import java.util.Set;
import java.util.function.Predicate;

/**
 * Pure Java decisions for BarelyCore's two-layer tooltip styling:
 * content (icon header + auto-width rarity divider) and frame (theme backdrop + border).
 */
public final class TooltipStyle {
    /** Mods that replace the vanilla tooltip frame; Core yields its frame skin automatically when any is loaded. */
    public static final Set<String> KNOWN_FRAME_MODS = Set.of(
            "legendarytooltips",
            "obscure_tooltips",
            "tooltipoverhaul"
    );

    private static final int MIN_BACKDROP_ALPHA = 0xCC;
    private static final int MAX_BACKDROP_ALPHA = 0xF5;

    private TooltipStyle() {
    }

    /** True when Core should apply its themed tooltip frame skin instead of leaving vanilla or another mod's frame. */
    public static boolean shouldStyleFrame(boolean restyleVanilla, boolean isVanillaStyle,
                                           Predicate<String> modLoaded) {
        if (!restyleVanilla || isVanillaStyle) {
            return false;
        }
        if (modLoaded != null) {
            for (String modId : KNOWN_FRAME_MODS) {
                if (modLoaded.test(modId)) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * Darkened, readable translucent backdrop derived from the theme's panel color.
     * {@code opacityPercent} is clamped to {@code 0..100} and mapped into a readable alpha band.
     */
    public static int backgroundColor(int panelArgb, int opacityPercent) {
        int clamped = Math.max(0, Math.min(100, opacityPercent));
        int alpha = MIN_BACKDROP_ALPHA + (int) Math.round((MAX_BACKDROP_ALPHA - MIN_BACKDROP_ALPHA) * (clamped / 100.0));
        int r = scaleChannel((panelArgb >> 16) & 0xFF, 0.35);
        int g = scaleChannel((panelArgb >> 8) & 0xFF, 0.35);
        int b = scaleChannel(panelArgb & 0xFF, 0.35);
        return (alpha << 24) | (r << 16) | (g << 8) | b;
    }

    /** Slightly darker bottom gradient stop so the tooltip frame keeps subtle depth. */
    public static int backgroundEndColor(int backgroundStartArgb) {
        int alpha = (backgroundStartArgb >>> 24) & 0xFF;
        int r = scaleChannel((backgroundStartArgb >> 16) & 0xFF, 0.72);
        int g = scaleChannel((backgroundStartArgb >> 8) & 0xFF, 0.72);
        int b = scaleChannel(backgroundStartArgb & 0xFF, 0.72);
        return (alpha << 24) | (r << 16) | (g << 8) | b;
    }

    /** Opaque rarity tint when {@code rarityRgb} is present (non-common rarity), otherwise the theme border color. */
    public static int borderColor(int themeBorderArgb, Integer rarityRgb) {
        if (rarityRgb != null) {
            return 0xFF000000 | (rarityRgb & 0xFFFFFF);
        }
        return 0xFF000000 | (themeBorderArgb & 0xFFFFFF);
    }

    /** Bottom border gradient stop derived from the top border color. */
    public static int borderEndColor(int borderStartArgb) {
        int r = scaleChannel((borderStartArgb >> 16) & 0xFF, 0.62);
        int g = scaleChannel((borderStartArgb >> 8) & 0xFF, 0.62);
        int b = scaleChannel(borderStartArgb & 0xFF, 0.62);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    /** Translucent horizontal rule color matching the tooltip border. */
    public static int dividerColor(int borderArgb) {
        return 0xA0000000 | (borderArgb & 0xFFFFFF);
    }

    private static int scaleChannel(int value, double factor) {
        return Math.max(0, Math.min(255, (int) Math.round(value * factor)));
    }
}
