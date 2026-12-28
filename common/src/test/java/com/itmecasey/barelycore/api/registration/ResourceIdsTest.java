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

    @Test
    void parsesAndTransformsIds() {
        assertEquals("minecraft:stone", ResourceIds.parse("stone"));
        assertEquals("examplemod:iron_ingot", ResourceIds.parse("examplemod:iron_ingot"));
        assertEquals("examplemod", ResourceIds.namespaceOf("examplemod:iron_ingot"));
        assertEquals("iron_ingot", ResourceIds.pathOf("examplemod:iron_ingot"));
        assertEquals("examplemod:gold_ingot", ResourceIds.withPath("examplemod:iron_ingot", "gold_ingot"));
        assertEquals("examplemod:block/iron_ingot", ResourceIds.withPrefix("examplemod:iron_ingot", "block/"));
        assertThrows(IllegalArgumentException.class, () -> ResourceIds.parse("a:b:c"));
    }
}
