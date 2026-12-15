package com.itmecasey.barelycore.api.registration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class ResourceIdsTest {
    @Test
    void validatesResourceLocationsAndBuildsTranslationKeys() {
        assertEquals("examplemod:machine/tin_ingot", ResourceIds.resource("examplemod", "machine/tin_ingot"));
        assertEquals("item.examplemod.machine.tin_ingot", ResourceIds.itemTranslationKey("examplemod", "machine/tin_ingot"));
        assertEquals("tooltip.examplemod.energy", ResourceIds.tooltipTranslationKey("examplemod", "energy"));
    }

    @Test
    void rejectsInvalidResourceParts() {
        assertThrows(IllegalArgumentException.class, () -> ResourceIds.resource("Example", "thing"));
        assertThrows(IllegalArgumentException.class, () -> ResourceIds.resource("example", "../thing"));
        assertThrows(NullPointerException.class, () -> ResourceIds.resource(null, "thing"));
    }
}
