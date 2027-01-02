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
     * Readable translucent backdrop derived directly from the theme's panel color.
     * {@code opacityPercent} is clamped to {@code 0..100} and mapped into a readable alpha band.
     */
    public static int backgroundColor(int panelArgb, int opacityPercent) {
        int clamped = Math.max(0, Math.min(100, opacityPercent));
        int alpha = MIN_BACKDROP_ALPHA + (int) Math.round((MAX_BACKDROP_ALPHA - MIN_BACKDROP_ALPHA) * (clamped / 100.0));
        int r = scaleChannel((panelArgb >> 16) & 0xFF, 0.90);
        int g = scaleChannel((panelArgb >> 8) & 0xFF, 0.90);
        int b = scaleChannel(panelArgb & 0xFF, 0.90);
        return (alpha << 24) | (r << 16) | (g << 8) | b;
    }

    /** Slightly darker bottom gradient stop so the tooltip frame keeps subtle depth. */
    public static int backgroundEndColor(int backgroundStartArgb) {
        int alpha = (backgroundStartArgb >>> 24) & 0xFF;
        int r = scaleChannel((backgroundStartArgb >> 16) & 0xFF, 0.80);
        int g = scaleChannel((backgroundStartArgb >> 8) & 0xFF, 0.80);
        int b = scaleChannel(backgroundStartArgb & 0xFF, 0.80);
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

    /** True when the given ARGB color is perceptually bright (so dark ink should be used on top of it). */
    public static boolean isLightColor(int argb) {
        int r = (argb >> 16) & 0xFF;
        int g = (argb >> 8) & 0xFF;
        int b = argb & 0xFF;
        double luminance = (0.2126 * r + 0.7152 * g + 0.0722 * b) / 255.0;
        return luminance > 0.52;
    }

    /**
     * Adjusts a tooltip text color so plain/gray/white vanilla text stays legible on light themes,
     * while preserving intentional semantic colors (green attributes, gold/aqua/magenta rarity, etc.).
     */
    public static int readableTextColor(int panelArgb, int themeTextArgb, int themeMutedArgb, Integer srcRgb) {
        if (!isLightColor(panelArgb)) {
            return srcRgb == null ? (0xFF000000 | (themeTextArgb & 0xFFFFFF)) : (0xFF000000 | (srcRgb & 0xFFFFFF));
        }
        if (srcRgb == null) {
            return 0xFF000000 | (themeTextArgb & 0xFFFFFF);
        }
        int rgb = srcRgb & 0xFFFFFF;
        // Vanilla WHITE (0xFFFFFF), GRAY (0xAAAAAA), or DARK_GRAY (0x555555)
        if (rgb == 0xFFFFFF) {
            return 0xFF000000 | (themeTextArgb & 0xFFFFFF);
        }
        if (rgb == 0xAAAAAA || rgb == 0x555555) {
            return 0xFF000000 | (themeMutedArgb & 0xFFFFFF);
        }
        // Any other light color with very low saturation (e.g. near-white modded lines) -> dark theme text.
        int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF;
        int max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b));
        if (max > 180 && (max - min) < 40) {
            return 0xFF000000 | (themeTextArgb & 0xFFFFFF);
        }
        return 0xFF000000 | rgb;
    }

    private static int scaleChannel(int value, double factor) {
        return Math.max(0, Math.min(255, (int) Math.round(value * factor)));
    }
}
