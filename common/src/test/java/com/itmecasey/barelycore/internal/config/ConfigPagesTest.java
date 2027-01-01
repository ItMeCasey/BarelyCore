package com.itmecasey.barelycore.internal.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.itmecasey.barelycore.internal.config.ConfigPages.Line;
import com.itmecasey.barelycore.internal.config.ConfigPages.Section;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

class ConfigPagesTest {
    private static Section<String> section(String title, int size) {
        return new Section<>(title, Collections.nCopies(size, "value"));
    }

    @Test
    void aSectionMovesToTheNextPageWhole() {
        var pages = ConfigPages.paginate(List.of(section("A", 5), section("B", 5)), 10);
        assertEquals(2, pages.size());
        assertEquals(6, pages.get(0).size());
        assertEquals(new Line(1, -1), pages.get(1).get(0));
        assertEquals(1, ConfigPages.pageOf(pages, 1));
    }

    @Test
    void onlyALongSectionIsSplit() {
        var pages = ConfigPages.paginate(List.of(section("A", 2), section("B", 12), section("C", 1)), 10);
        assertEquals(List.of(3, 10, 6), pages.stream().map(List::size).toList());
        assertEquals(new Line(1, -1), pages.get(2).get(0));
    }

    @Test
    void noHeaderRowWithoutATitle() {
        assertEquals(new Line(0, 0), ConfigPages.paginate(List.of(section("", 3)), 10).get(0).get(0));
    }

    @Test
    void searchLooksAtSectionAndName() {
        var sections = List.of(new Section<>("Ground Dust", List.of("Speed", "Enabled")),
                new Section<>("Water Foam", List.of("Speed")));
        var found = ConfigPages.search(sections, " dust SPEED ", Section::title, name -> name);
        assertEquals(List.of(new Section<>("Ground Dust", List.of("Speed"))), found);
        assertEquals(sections, ConfigPages.search(sections, "", Section::title, name -> name));
    }
}
