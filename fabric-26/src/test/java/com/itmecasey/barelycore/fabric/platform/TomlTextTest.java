package com.itmecasey.barelycore.fabric.platform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class TomlTextTest {
    @Test
    void readsBackWhatItWrites() {
        String text = TomlText.write(List.of(
                new TomlText.Entry("", "enabled", "Two\nlines", true),
                new TomlText.Entry("scan.area", "range", null, 8),
                new TomlText.Entry("", "name", null, "a \"quoted\" # value\\")));
        var values = TomlText.read(text);
        assertEquals("true", values.get("enabled"));
        assertEquals("8", values.get("scan.area.range"));
        assertEquals("a \"quoted\" # value\\", values.get("name"));
    }
}
