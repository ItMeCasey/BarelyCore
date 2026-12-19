package com.itmecasey.barelycore.api.flora;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.itmecasey.barelycore.api.material.MaterialAsset;
import com.itmecasey.barelycore.api.material.MaterialEffect;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

class FloraBuildersTest {
    @Test
    void treeBuilderGeneratesColumnLogsPlanksLeavesSaplingAndData() {
        byte[] customSapling = {1, 2, 3, 4};
        TreeSpec tree = TreeBuilder.create("examplemod", "emberwood", "Emberwood")
                .logColor(0x4C222D)
                .heartwoodColor(0xA83D4E)
                .leafColor(0xE86E32)
                .woodVariant(2)
                .saplingVariant(5)
                .saplingEffect(MaterialEffect.EMBERS)
                .customSapling(TextureSource.png(customSapling))
                .build();
        Map<String, byte[]> assets = toMap(FloraAssets.create(tree));
        assertTrue(assets.containsKey("assets/examplemod/textures/block/emberwood_log.png"));
        assertTrue(assets.containsKey("assets/examplemod/textures/block/emberwood_log_top.png"));
        assertTrue(assets.containsKey("assets/examplemod/textures/block/stripped_emberwood_log.png"));
        assertTrue(assets.containsKey("assets/examplemod/textures/block/emberwood_planks.png"));
        assertTrue(assets.containsKey("assets/examplemod/textures/block/emberwood_leaves.png"));
        assertArrayEquals(customSapling, assets.get("assets/examplemod/textures/block/emberwood_sapling.png"));
        assertFalse(assets.containsKey("assets/examplemod/textures/block/emberwood_sapling.png.mcmeta"));
        assertTrue(text(assets, "assets/examplemod/models/block/emberwood_log.json").contains("minecraft:block/cube_column"));
        assertTrue(text(assets, "assets/examplemod/blockstates/emberwood_log.json").contains("axis=x"));

        Map<String, byte[]> data = toMap(FloraData.create(tree));
        assertTrue(data.containsKey("data/examplemod/recipe/emberwood_planks_from_log.json"));
        assertTrue(data.containsKey("data/minecraft/tags/block/logs.json"));
        assertTrue(data.containsKey("data/minecraft/tags/block/saplings.json"));
        assertTrue(data.containsKey("data/minecraft/tags/block/mineable/axe.json"));
        assertTrue(data.containsKey("data/minecraft/tags/block/mineable/hoe.json"));
    }

    @Test
    void cropBuilderSupportsDefaultStagesCustomOverridesAndExistingSeed() throws Exception {
        CropSpec crop = CropBuilder.create("examplemod", "astrite_vine", "Astrite Vine")
                .style(CropStyle.VINE)
                .foliageColor(0x2E7E78)
                .cropColor(0x44E2F0)
                .maxAge(7)
                .seedVariant(3)
                .customSeed(TextureSource.existing("examplemod:item/custom_astrite_seed"))
                .stageEffect(3, MaterialEffect.SPARKLE)
                .dropItem("examplemod:astrite_berry")
                .dropCount(1, 3)
                .build();
        assertEquals(0, crop.visualStageForAge(0));
        assertEquals(3, crop.visualStageForAge(7));

        Map<String, byte[]> assets = toMap(FloraAssets.create(crop));
        for (int s = 0; s < 4; s++) {
            BufferedImage img = ImageIO.read(new ByteArrayInputStream(
                    assets.get("assets/examplemod/textures/block/astrite_vine_stage" + s + ".png")));
            assertEquals(32, img.getWidth());
            assertEquals(s == 3 ? 32 * MaterialEffect.SPARKLE.frames() : 32, img.getHeight());
        }
        assertTrue(assets.containsKey("assets/examplemod/textures/block/astrite_vine_stage3.png.mcmeta"));
        assertFalse(assets.containsKey("assets/examplemod/textures/item/astrite_vine_seeds.png"));
        assertTrue(text(assets, "assets/examplemod/models/item/astrite_vine_seeds.json")
                .contains("examplemod:item/custom_astrite_seed"));
        var blockstate = JsonParser.parseString(text(assets, "assets/examplemod/blockstates/astrite_vine.json"))
                .getAsJsonObject().getAsJsonObject("variants");
        assertEquals(8, blockstate.size());

        Map<String, byte[]> data = toMap(FloraData.create(crop));
        assertTrue(text(data, "data/examplemod/loot_table/blocks/astrite_vine.json").contains("astrite_berry"));
        assertTrue(data.containsKey("data/minecraft/tags/block/crops.json"));
        assertTrue(data.containsKey("data/c/tags/item/seeds.json"));
    }

    @Test
    void plantBuilderRendersAllDefaultStyles() throws Exception {
        for (PlantStyle style : PlantStyle.values()) {
            PlantSpec plant = PlantBuilder.create("examplemod", "test_" + style.templateName(), "Test Plant")
                    .style(style)
                    .colors(0x469644, 0x7A4A28)
                    .build();
            Map<String, byte[]> assets = toMap(FloraAssets.create(plant));
            BufferedImage img = ImageIO.read(new ByteArrayInputStream(
                    assets.get("assets/examplemod/textures/block/test_" + style.templateName() + ".png")));
            assertEquals(32, img.getWidth(), style.name());
            assertEquals(32, img.getHeight(), style.name());
        }
    }

    @Test
    void flowerBuilderUsesThreeColorsAndGeneratesPottedAndDyeData() throws Exception {
        for (FlowerStyle style : FlowerStyle.values()) {
            FlowerSpec a = FlowerBuilder.create("examplemod", "f_" + style.templateName(), "Flower")
                    .style(style)
                    .colors(0x3F9442, 0xE03E4E, 0xF7CF46)
                    .dyeOutput("minecraft:red_dye")
                    .build();
            FlowerSpec b = FlowerBuilder.create("examplemod", "f_" + style.templateName(), "Flower")
                    .style(style)
                    .colors(0x3F9442, 0xE03E4E, 0x38D4E6)
                    .build();
            Map<String, byte[]> assetsA = toMap(FloraAssets.create(a));
            Map<String, byte[]> assetsB = toMap(FloraAssets.create(b));
            String texKey = "assets/examplemod/textures/block/f_" + style.templateName() + ".png";
            BufferedImage imgA = ImageIO.read(new ByteArrayInputStream(assetsA.get(texKey)));
            BufferedImage imgB = ImageIO.read(new ByteArrayInputStream(assetsB.get(texKey)));
            int same = 0, diff = 0;
            for (int y = 0; y < 32; y++) {
                for (int x = 0; x < 32; x++) {
                    if ((imgA.getRGB(x, y) >>> 24) == 0) continue;
                    if (imgA.getRGB(x, y) == imgB.getRGB(x, y)) same++;
                    else diff++;
                }
            }
            assertTrue(same > 0 && diff > 0, style.name() + " accent color should change only accent pixels");
            assertTrue(assetsA.containsKey("assets/examplemod/models/block/potted_f_" + style.templateName() + ".json"));

            Map<String, byte[]> data = toMap(FloraData.create(a));
            assertTrue(data.containsKey("data/examplemod/recipe/f_" + style.templateName() + "_to_dye.json"));
            assertTrue(data.containsKey("data/minecraft/tags/block/small_flowers.json"));
        }
    }

    @Test
    void floraWorldgenEmitsFeaturesPlacedFeaturesAndBiomeModifiers() {
        TreeSpec unspawned = TreeBuilder.create("examplemod", "plainwood", "Plainwood").build();
        Map<String, byte[]> treeOnly = toMap(FloraWorldgen.create(unspawned));
        assertTrue(treeOnly.containsKey("data/examplemod/worldgen/feature/plainwood_tree.json"));
        assertFalse(treeOnly.containsKey("data/examplemod/worldgen/placed_feature/plainwood_tree.json"));

        TreeSpec spawnedTree = TreeBuilder.create("examplemod", "emberwood", "Emberwood")
                .canopy(TreeCanopy.CHERRY)
                .trunkHeight(6, 2)
                .spawnInBiomes(BiomeSpawn.treesInBiomes("#minecraft:is_forest"))
                .build();
        Map<String, byte[]> treeGen = toMap(FloraWorldgen.create(spawnedTree));
        assertTrue(text(treeGen, "data/examplemod/worldgen/feature/emberwood_tree.json")
                .contains("minecraft:cherry_foliage_placer"));
        assertTrue(text(treeGen, "data/examplemod/worldgen/placed_feature/emberwood_tree.json")
                .contains("examplemod:emberwood_sapling"));
        assertTrue(treeGen.containsKey("data/examplemod/neoforge/biome_modifier/add_emberwood_tree.json"));
        assertTrue(treeGen.containsKey("data/examplemod/forge/biome_modifier/add_emberwood_tree.json"));

        CropSpec noSpawnCrop = CropBuilder.create("examplemod", "barley", "Barley").build();
        assertTrue(FloraWorldgen.create(noSpawnCrop).isEmpty());

        CropSpec wildCrop = CropBuilder.create("examplemod", "astrite_vine", "Astrite Vine")
                .maxAge(7)
                .spawnInBiomes(BiomeSpawn.inBiomes("#minecraft:is_plains", "minecraft:meadow").rarity(12))
                .build();
        Map<String, byte[]> cropGen = toMap(FloraWorldgen.create(wildCrop));
        String cropFeature = text(cropGen, "data/examplemod/worldgen/feature/astrite_vine_patch.json");
        assertTrue(cropFeature.contains("minecraft:simple_block"));
        assertTrue(cropFeature.contains("\"age\": \"7\""));
        assertTrue(cropGen.containsKey("data/examplemod/neoforge/biome_modifier/add_astrite_vine_patch.json"));
        assertTrue(cropGen.containsKey("data/examplemod/forge/biome_modifier/add_astrite_vine_patch.json"));

        PlantSpec wildPlant = PlantBuilder.create("examplemod", "glow_shroom", "Glow Shroom")
                .style(PlantStyle.MUSHROOM)
                .spawnInBiomes(BiomeSpawn.inBiomes("#minecraft:is_forest"))
                .build();
        assertTrue(toMap(FloraWorldgen.create(wildPlant))
                .containsKey("data/examplemod/worldgen/placed_feature/glow_shroom_patch.json"));

        FlowerSpec wildFlower = FlowerBuilder.create("examplemod", "astrite_star", "Astrite Star")
                .style(FlowerStyle.STAR)
                .spawnInBiomes(BiomeSpawn.inBiomes("minecraft:flower_forest"))
                .build();
        assertTrue(toMap(FloraWorldgen.create(wildFlower))
                .containsKey("data/examplemod/worldgen/placed_feature/astrite_star_patch.json"));

        var oreSpec = com.itmecasey.barelycore.api.material.OreWorldgen.builder("examplemod", "tin_ore")
                .stoneOre("examplemod:tin_ore")
                .deepslateOre("examplemod:deepslate_tin_ore")
                .veinSize(9)
                .veinsPerChunk(12)
                .heightRange(-32, 64)
                .build();
        Map<String, byte[]> oreGen = toMap(com.itmecasey.barelycore.api.material.OreWorldgen.create(oreSpec));
        assertTrue(text(oreGen, "data/examplemod/worldgen/feature/tin_ore.json").contains("minecraft:ore"));
        assertTrue(oreGen.containsKey("data/examplemod/worldgen/placed_feature/tin_ore.json"));
        assertTrue(text(oreGen, "data/examplemod/neoforge/biome_modifier/add_tin_ore.json").contains("underground_ores"));
        assertTrue(text(oreGen, "data/examplemod/forge/biome_modifier/add_tin_ore.json").contains("underground_ores"));
    }

    private static Map<String, byte[]> toMap(Iterable<MaterialAsset> assets) {
        Map<String, byte[]> map = new java.util.LinkedHashMap<>();
        for (MaterialAsset asset : assets) map.put(asset.path(), asset.contents());
        return map;
    }

    private static String text(Map<String, byte[]> assets, String path) {
        return new String(assets.get(path), StandardCharsets.UTF_8);
    }
}
