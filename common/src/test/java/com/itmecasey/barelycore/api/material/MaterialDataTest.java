package com.itmecasey.barelycore.api.material;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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

    @Test
    void tagsAllMaterialFormsAndCommonSuffixes() {
        var files = MaterialData.createAll(List.of(
                        item("voltite_crystal", MaterialForm.GEM),
                        item("ruby_gem", MaterialForm.GEM),
                        item("diamond", MaterialForm.GEM),
                        item("heliox_prism", MaterialForm.SHARD),
                        item("amethyst_shard", MaterialForm.SHARD),
                        item("tin_small_dust", MaterialForm.SMALL_DUST),
                        item("small_lead_dust", MaterialForm.SMALL_DUST),
                        item("tin_dirty_dust", MaterialForm.DIRTY_DUST),
                        item("dirty_lead_dust", MaterialForm.DIRTY_DUST),
                        item("tin_foil", MaterialForm.FOIL),
                        item("tin_ring", MaterialForm.RING),
                        item("crushed_tin", MaterialForm.CRUSHED),
                        item("lead_crushed", MaterialForm.CRUSHED),
                        item("tin_clump", MaterialForm.CLUMP),
                        item("gold_coin", MaterialForm.COIN))).stream()
                .collect(Collectors.toMap(MaterialAsset::path, a -> new String(a.contents(), StandardCharsets.UTF_8)));

        assertTrue(files.get("data/c/tags/item/gems/voltite.json").contains("demo:voltite_crystal"));
        assertTrue(files.get("data/c/tags/item/gems.json").contains("#c:gems/voltite"));
        assertFalse(files.containsKey("data/c/tags/item/gems/voltite_crystal.json"));
        assertTrue(files.get("data/c/tags/item/gems/ruby.json").contains("demo:ruby_gem"));
        assertTrue(files.get("data/c/tags/item/gems/diamond.json").contains("demo:diamond"));

        assertTrue(files.get("data/c/tags/item/shards/heliox.json").contains("demo:heliox_prism"));
        assertTrue(files.get("data/c/tags/item/shards.json").contains("#c:shards/heliox"));
        assertTrue(files.get("data/c/tags/item/shards/amethyst.json").contains("demo:amethyst_shard"));

        assertTrue(files.get("data/c/tags/item/small_dusts/tin.json").contains("demo:tin_small_dust"));
        assertTrue(files.get("data/c/tags/item/small_dusts/lead.json").contains("demo:small_lead_dust"));
        assertTrue(files.get("data/c/tags/item/dirty_dusts/tin.json").contains("demo:tin_dirty_dust"));
        assertTrue(files.get("data/c/tags/item/dirty_dusts/lead.json").contains("demo:dirty_lead_dust"));
        assertTrue(files.get("data/c/tags/item/foils/tin.json").contains("demo:tin_foil"));
        assertTrue(files.get("data/c/tags/item/rings/tin.json").contains("demo:tin_ring"));
        assertTrue(files.get("data/c/tags/item/crushed_raw_materials/tin.json").contains("demo:crushed_tin"));
        assertTrue(files.get("data/c/tags/item/crushed_raw_materials/lead.json").contains("demo:lead_crushed"));
        assertTrue(files.get("data/c/tags/item/clumps/tin.json").contains("demo:tin_clump"));
        assertTrue(files.get("data/c/tags/item/coins/gold.json").contains("demo:gold_coin"));
    }

    @Test
    void tagsCrystalPrismNatureAndDimensionOres() {
        var files = MaterialData.createAll(List.of(
                        item("voltite_crystal", MaterialForm.CRYSTAL),
                        item("heliox_prism", MaterialForm.PRISM),
                        item("flax_fibers", MaterialForm.FIBERS),
                        item("hemp_fiber", MaterialForm.FIBERS),
                        item("flax_seeds", MaterialForm.SEED),
                        item("ember_leaves", MaterialForm.LEAVES),
                        item("ember_sapling", MaterialForm.SAPLING),
                        item("ember_log", MaterialForm.LOG),
                        item("stripped_ember_log", MaterialForm.STRIPPED_LOG),
                        item("ember_planks", MaterialForm.PLANKS),
                        item("deepslate_tin_ore", MaterialForm.DEEPSLATE_ORE),
                        item("nether_voltite_ore", MaterialForm.NETHER_ORE),
                        item("end_heliox_ore", MaterialForm.END_ORE),
                        item("raw_tin_block", MaterialForm.RAW_BLOCK),
                        item("voltite_crystal_block", MaterialForm.CRYSTAL_BLOCK))).stream()
                .collect(Collectors.toMap(MaterialAsset::path, a -> new String(a.contents(), StandardCharsets.UTF_8)));

        assertTrue(files.get("data/c/tags/item/gems/voltite.json").contains("demo:voltite_crystal"));
        assertTrue(files.get("data/c/tags/item/shards/heliox.json").contains("demo:heliox_prism"));
        assertTrue(files.get("data/c/tags/item/fibers/flax.json").contains("demo:flax_fibers"));
        assertTrue(files.get("data/c/tags/item/fibers/hemp.json").contains("demo:hemp_fiber"));
        assertTrue(files.get("data/c/tags/item/seeds/flax.json").contains("demo:flax_seeds"));

        assertTrue(files.get("data/minecraft/tags/block/mineable/hoe.json").contains("demo:ember_leaves"));
        assertTrue(files.get("data/minecraft/tags/block/leaves.json").contains("demo:ember_leaves"));
        assertTrue(files.get("data/minecraft/tags/item/leaves.json").contains("demo:ember_leaves"));
        assertTrue(files.get("data/minecraft/tags/block/saplings.json").contains("demo:ember_sapling"));
        assertTrue(files.get("data/minecraft/tags/item/saplings.json").contains("demo:ember_sapling"));
        assertFalse(files.getOrDefault("data/minecraft/tags/block/mineable/pickaxe.json", "").contains("demo:ember_sapling"));
        assertTrue(files.get("data/minecraft/tags/block/logs.json").contains("demo:stripped_ember_log"));
        assertTrue(files.get("data/minecraft/tags/block/mineable/axe.json").contains("demo:stripped_ember_log"));
        assertTrue(files.get("data/minecraft/tags/block/planks.json").contains("demo:ember_planks"));

        assertTrue(files.get("data/c/tags/item/ores/tin.json").contains("demo:deepslate_tin_ore"));
        assertTrue(files.get("data/c/tags/block/ores_in_ground/deepslate.json").contains("demo:deepslate_tin_ore"));
        assertTrue(files.get("data/c/tags/item/ores/voltite.json").contains("demo:nether_voltite_ore"));
        assertTrue(files.get("data/c/tags/block/ores_in_ground/netherrack.json").contains("demo:nether_voltite_ore"));
        assertTrue(files.get("data/c/tags/item/ores/heliox.json").contains("demo:end_heliox_ore"));
        assertTrue(files.get("data/c/tags/block/ores_in_ground/end_stone.json").contains("demo:end_heliox_ore"));

        assertTrue(files.get("data/c/tags/item/storage_blocks/raw_tin.json").contains("demo:raw_tin_block"));
        assertTrue(files.get("data/c/tags/item/storage_blocks/voltite.json").contains("demo:voltite_crystal_block"));
    }
}
