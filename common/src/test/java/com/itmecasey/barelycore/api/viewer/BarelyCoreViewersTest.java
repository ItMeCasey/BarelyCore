package com.itmecasey.barelycore.api.viewer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class BarelyCoreViewersTest {
    @AfterEach
    void tearDown() {
        BarelyCoreViewers.clear();
    }

    @Test
    void registersAndSnapshotsInfos() {
        BarelyCoreViewers.itemInfo("examplemod:crusher", "info.examplemod.crusher.1");
        assertEquals(1, BarelyCoreViewers.infos().size());
        assertEquals(List.of("examplemod:crusher"), BarelyCoreViewers.infos().get(0).targetIds());
        assertEquals(List.of("info.examplemod.crusher.1"), BarelyCoreViewers.infos().get(0).descriptionKeys());
        assertThrows(UnsupportedOperationException.class,
                () -> BarelyCoreViewers.infos().add(new ViewerInfo(List.of("a:b"), List.of("k"))));
    }

    @Test
    void rejectsEmptyTargetsOrDescriptions() {
        assertThrows(IllegalArgumentException.class, () -> new ViewerInfo(List.of(), List.of("k")));
        assertThrows(IllegalArgumentException.class, () -> new ViewerInfo(List.of("a:b"), List.of()));
    }
}
