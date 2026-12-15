package com.itmecasey.barelycore.api.material;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MaterialDataTest {
    private static MaterialItem item(String id, MaterialForm form) {
        return new MaterialItem("demo", id, id, form, 0x8899AA);
    }

    @Test
    void relatesFormsByTheirIds() {
        var files = MaterialData.createAll(List.of(item("tin_ingot", MaterialForm.INGOT),
                        item("tin_block", MaterialForm.STORAGE_BLOCK), item("raw_tin", MaterialForm.RAW),
                        item("odd_thing", MaterialForm.ORE))).stream()
                .collect(Collectors.toMap(MaterialAsset::path, a -> new String(a.contents(), StandardCharsets.UTF_8)));
        assertTrue(files.containsKey("data/demo/loot_table/blocks/tin_block.json"));
        assertTrue(files.containsKey("data/demo/recipe/tin_block.json"));
        assertTrue(files.containsKey("data/demo/recipe/tin_ingot_from_raw_smelting.json"));
        assertTrue(files.containsKey("data/c/tags/item/storage_blocks/tin.json"));
        assertTrue(files.containsKey("data/c/tags/block/storage_blocks/tin.json"));
        assertTrue(files.get("data/minecraft/tags/block/mineable/pickaxe.json").contains("demo:odd_thing"));
        assertTrue(files.containsKey("data/demo/loot_table/blocks/odd_thing.json"));
        assertEquals(false, files.keySet().stream().anyMatch(path -> path.contains("tags/item/ores")));
    }

    @Test
    void installKeepsWhatATagAlreadyLists(@TempDir Path root) throws Exception {
        Path tag = root.resolve("data/minecraft/tags/block/mineable/pickaxe.json");
        Files.createDirectories(tag.getParent());
        Files.writeString(tag, "{\"values\":[\"demo:machine\"]}");
        MaterialData.install(root, List.of(item("tin_block", MaterialForm.STORAGE_BLOCK)), false);
        var values = JsonParser.parseString(Files.readString(tag)).getAsJsonObject().getAsJsonArray("values");
        assertEquals(2, values.size());
    }
}
