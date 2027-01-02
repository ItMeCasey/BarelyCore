package com.itmecasey.barelycore.internal.tooltip;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TooltipStyleTest {
    @Test
    void yieldsWhenRestyleDisabledOrVanillaSelected() {
        assertFalse(TooltipStyle.shouldStyleFrame(false, false, id -> false));
        assertFalse(TooltipStyle.shouldStyleFrame(true, true, id -> false));
        assertTrue(TooltipStyle.shouldStyleFrame(true, false, id -> false));
    }

    @Test
    void yieldsWhenKnownFrameModLoaded() {
        assertFalse(TooltipStyle.shouldStyleFrame(true, false, id -> id.equals("legendarytooltips")));
        assertFalse(TooltipStyle.shouldStyleFrame(true, false, id -> id.equals("obscure_tooltips")));
        assertFalse(TooltipStyle.shouldStyleFrame(true, false, id -> id.equals("tooltipoverhaul")));
        assertTrue(TooltipStyle.shouldStyleFrame(true, false, id -> id.equals("orangepeel")));
    }

    @Test
    void rarityOverridesThemeBorder() {
        assertEquals(0xFF625C8E, TooltipStyle.borderColor(0xFF625C8E, null));
        assertEquals(0xFF55FFFF, TooltipStyle.borderColor(0xFF625C8E, 0x0055FFFF));
        assertEquals(0xA055FFFF, TooltipStyle.dividerColor(0xFF55FFFF));
    }

    @Test
    void readableTextAdaptsToLightPanelsWhileKeepingAccents() {
        assertTrue(TooltipStyle.isLightColor(0xFFE6E6EF));
        assertFalse(TooltipStyle.isLightColor(0xFF1A1830));
        assertEquals(0xFF1A1830, TooltipStyle.readableTextColor(0xFFE6E6EF, 0xFF1A1830, 0xFF5A5A76, null));
        assertEquals(0xFF5A5A76, TooltipStyle.readableTextColor(0xFFE6E6EF, 0xFF1A1830, 0xFF5A5A76, 0xAAAAAA));
        assertEquals(0xFF00AA00, TooltipStyle.readableTextColor(0xFFE6E6EF, 0xFF1A1830, 0xFF5A5A76, 0x00AA00));
    }

    @Test
    void backgroundClampsOpacityAndDarkensPanel() {
        int low = TooltipStyle.backgroundColor(0xFF1A1830, -50);
        int high = TooltipStyle.backgroundColor(0xFF1A1830, 150);
        assertEquals(0xCC, (low >>> 24) & 0xFF);
        assertEquals(0xF5, (high >>> 24) & 0xFF);
        int end = TooltipStyle.backgroundEndColor(high);
        assertEquals((high >>> 24) & 0xFF, (end >>> 24) & 0xFF);
        assertTrue((end & 0xFF) <= (high & 0xFF));
    }
}
