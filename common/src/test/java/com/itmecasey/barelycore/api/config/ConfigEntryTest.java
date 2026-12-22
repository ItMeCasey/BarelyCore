package com.itmecasey.barelycore.api.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.itmecasey.barelycore.internal.config.ConfigRecorder;
import com.itmecasey.barelycore.internal.config.ConfigRegistry;
import com.itmecasey.barelycore.internal.config.ConfigText;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class ConfigEntryTest {
    enum Mode { OFF, ON, AUTO }

    @Test
    void listsKeepTheirStringsAndRefuseOthers() {
        List<List<String>> held = new java.util.ArrayList<>(List.of(List.of("a")));
        var recorder = new ConfigRecorder("listtest", "listtest.toml");
        recorder.define("names", List.of("a"), () -> held.get(0), value -> held.set(0, value));
        recorder.finish(() -> true, () -> {});
        ConfigEntry entry = ConfigRegistry.entries("listtest").get(0);
        assertEquals(ConfigEntry.Kind.LIST, entry.kind());
        entry.set(List.of("b, c", "d"));
        assertEquals(List.of("b, c", "d"), held.get(0));
        assertFalse(entry.accepts(List.of(1)));
        entry.set(List.of());
        assertEquals(List.of(), held.get(0));
    }

    @Test
    void listTextSurvivesARoundTrip() {
        List<String> odd = List.of("plain", "with \"quotes\"", "back\\slash", "a # hash, and ] bracket", "two\nlines");
        assertEquals(odd, com.itmecasey.barelycore.internal.config.TomlLists.read(com.itmecasey.barelycore.internal.config.TomlLists.write(odd)));
        assertEquals(List.of(), com.itmecasey.barelycore.internal.config.TomlLists.read("[]"));
        assertEquals(null, com.itmecasey.barelycore.internal.config.TomlLists.read("text"));
        assertEquals(null, com.itmecasey.barelycore.internal.config.TomlLists.read("[\"open"));
    }

    @Test
    void recordsEntriesWithTheirSectionsAndText() {
        boolean[] flag = {true};
        int[] number = {4};
        Mode[] mode = {Mode.AUTO};
        AtomicInteger saves = new AtomicInteger();
        boolean[] loaded = {false};
        var recorder = new ConfigRecorder("recordtest", "recordtest.toml");
        recorder.comment("Turns it on");
        recorder.translation("recordtest.config.flag");
        recorder.define("flag", true, () -> flag[0], value -> flag[0] = value);
        recorder.push("limits");
        recorder.define("range", 4, 1, 8, () -> number[0], value -> number[0] = value);
        recorder.pop();
        recorder.define("mode", Mode.AUTO, () -> mode[0], value -> mode[0] = value);
        recorder.finish(() -> loaded[0], saves::incrementAndGet);

        List<ConfigEntry> entries = ConfigRegistry.entries("recordtest");
        assertEquals(3, entries.size());
        ConfigEntry flagEntry = entries.get(0);
        assertEquals("Turns it on", flagEntry.comment());
        assertEquals("recordtest.config.flag", flagEntry.translationKey());
        assertEquals(List.of(), flagEntry.path());
        assertEquals(List.of("limits"), entries.get(1).path());
        assertEquals(ConfigEntry.Kind.INT, entries.get(1).kind());
        assertEquals(1, entries.get(1).min().intValue());
        assertEquals(List.of("OFF", "ON", "AUTO"), entries.get(2).options());
        assertEquals(null, entries.get(2).comment());

        assertFalse(flagEntry.editable());
        assertThrows(IllegalStateException.class, () -> flagEntry.set(false));
        loaded[0] = true;
        flagEntry.set(false);
        assertFalse(flag[0]);
        assertEquals(1, saves.get());
        entries.get(1).set(7);
        assertEquals(7, number[0]);
        assertFalse(entries.get(1).accepts(9));
        assertThrows(IllegalArgumentException.class, () -> entries.get(1).set(9));
        entries.get(2).set("OFF");
        assertEquals(Mode.OFF, mode[0]);
        entries.get(2).set(Mode.ON);
        assertEquals(Mode.ON, mode[0]);
        assertFalse(entries.get(2).accepts("MAYBE"));
        flagEntry.reset();
        assertTrue(flag[0]);
    }

    @Test
    void humanizesNames() {
        assertEquals("Max Range", ConfigText.humanize("maxRange"));
        assertEquals("Max Range", ConfigText.humanize("max_range"));
        assertEquals("Use Gui Scale", ConfigText.humanize("useGUIScale"));
        assertEquals("Speed2", ConfigText.humanize("speed2"));
    }
}
