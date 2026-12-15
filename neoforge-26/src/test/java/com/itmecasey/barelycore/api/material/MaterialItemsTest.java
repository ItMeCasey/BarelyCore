package com.itmecasey.barelycore.api.material;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class MaterialItemsTest {
    @Test
    void rejectsDuplicateIdsBeforeRegisteringAnyItems() {
        MaterialItem ingot = new MaterialItem("example", "tin", "Tin", MaterialForm.INGOT, 0xAABBCC);
        MaterialItem plate = new MaterialItem("example", "tin", "Tin Plate", MaterialForm.PLATE, 0xAABBCC);
        AtomicInteger registrations = new AtomicInteger();

        assertThrows(IllegalArgumentException.class,
                () -> MaterialItems.registerAll(List.of(ingot, plate), (id, item) -> registrations.incrementAndGet()));
        assertEquals(0, registrations.get());
    }

    @Test
    void blockFormsAreNotPlainItems() {
        MaterialItem block = new MaterialItem("example", "tin_block", "Block of Tin", MaterialForm.STORAGE_BLOCK, 0xAABBCC);
        assertThrows(IllegalArgumentException.class, () -> MaterialItems.create(block));
    }

}
