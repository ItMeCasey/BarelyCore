package com.itmecasey.barelycore.api.material;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

class MaterialAssetsTest {
    @Test
    void createsPngModelItemDefinitionAndComposableLanguageAsset() {
        MaterialItem item = new MaterialItem("examplemod", "tin_ingot", "Tin \"Ingot\"", MaterialForm.INGOT, 0xAABBCC);
        Map<String, byte[]> assets = MaterialAssets.create(item).stream().collect(Collectors.toMap(MaterialAsset::path, MaterialAsset::contents));

        assertEquals(4, assets.size());
        assertTrue(assets.containsKey("assets/examplemod/textures/item/tin_ingot.png"));
        assertTrue(assets.containsKey("assets/examplemod/models/item/tin_ingot.json"));
        assertTrue(assets.containsKey("assets/examplemod/items/tin_ingot.json"));
        String language = text(assets, "assets/examplemod/lang/en_us.json");
        assertEquals("Tin \"Ingot\"", JsonParser.parseString(language).getAsJsonObject()
                .get("item.examplemod.tin_ingot").getAsString());
        assertEquals("{\"parent\":\"minecraft:item/generated\",\"textures\":{\"layer0\":\"examplemod:item/tin_ingot\"}}",
            text(assets, "assets/examplemod/models/item/tin_ingot.json"));
        assertEquals("{\"model\":{\"type\":\"minecraft:model\",\"model\":\"examplemod:item/tin_ingot\"}}",
            text(assets, "assets/examplemod/items/tin_ingot.json"));
        assertTrue(assets.get("assets/examplemod/textures/item/tin_ingot.png").length > 8);
    }

    @Test
    void generatedIdsAndNamesAreValidated() {
        assertThrows(IllegalArgumentException.class, () -> new MaterialItem("BadNamespace", "tin", "Tin", MaterialForm.INGOT, 0));
        assertThrows(IllegalArgumentException.class, () -> new MaterialItem("examplemod", "../tin", "Tin", MaterialForm.INGOT, 0));
        assertThrows(IllegalArgumentException.class, () -> new MaterialItem("examplemod", "tin", "  ", MaterialForm.INGOT, 0));
        assertThrows(IllegalArgumentException.class, () -> new MaterialItem("examplemod", "tin", "Tin", MaterialForm.INGOT, 0x01000000));
    }

    @Test
    void assetBytesAreDefensivelyCopied() {
        byte[] source = {1, 2, 3};
        MaterialAsset asset = new MaterialAsset("assets/examplemod/test.bin", source);
        source[0] = 9;
        byte[] first = asset.contents();
        assertArrayEquals(new byte[] {1, 2, 3}, first);
        assertNotSame(first, asset.contents());
    }

    @Test
    void createAllGeneratesDistinctItemsAndRejectsDuplicatePaths() {
        List<MaterialAsset> assets = MaterialAssets.createAll(List.of(
            new MaterialItem("examplemod", "tin_ingot", "Tin Ingot", MaterialForm.INGOT, 0xAABBCC),
            new MaterialItem("examplemod", "tin_plate", "Tin Plate", MaterialForm.PLATE, 0xAABBCC)));
        assertEquals(7, assets.size());
        String language = assets.stream().filter(asset -> asset.path().equals("assets/examplemod/lang/en_us.json"))
                .map(asset -> new String(asset.contents(), StandardCharsets.UTF_8)).findFirst().orElseThrow();
        var translations = JsonParser.parseString(language).getAsJsonObject();
        assertEquals("Tin Ingot", translations.get("item.examplemod.tin_ingot").getAsString());
        assertEquals("Tin Plate", translations.get("item.examplemod.tin_plate").getAsString());
        assertThrows(IllegalArgumentException.class, () -> MaterialAssets.createAll(List.of(
            new MaterialItem("examplemod", "tin", "Tin", MaterialForm.INGOT, 0xAABBCC),
            new MaterialItem("examplemod", "tin", "Other Tin", MaterialForm.GEAR, 0xAABBCC))));
    }

    @Test
    void installMergesTheNormalLocaleFileAndKeepsExistingTranslations() throws IOException {
        Path root = Files.createTempDirectory("barelycore-materials");
        Path language = root.resolve("assets/examplemod/lang/en_us.json");
        Files.createDirectories(language.getParent());
        Files.writeString(language, "{\"item.examplemod.existing\":\"Existing Item\"}");

        MaterialAssets.install(root, List.of(new MaterialItem("examplemod", "tin", "Tin", MaterialForm.INGOT, 0xAABBCC)));

        assertTrue(Files.exists(root.resolve("assets/examplemod/textures/item/tin.png")));
        var translations = JsonParser.parseString(Files.readString(language)).getAsJsonObject();
        assertEquals("Existing Item", translations.get("item.examplemod.existing").getAsString());
        assertEquals("Tin", translations.get("item.examplemod.tin").getAsString());
        assertThrows(IOException.class, () -> MaterialAssets.install(root,
            List.of(new MaterialItem("examplemod", "tin", "Tin", MaterialForm.INGOT, 0xAABBCC))));
        try (var paths = Files.walk(root)) {
            assertEquals(4, paths.filter(Files::isRegularFile).count());
        }
    }

    @Test
    void translationConflictAbortsBeforeWritingItemFiles() throws IOException {
        Path root = Files.createTempDirectory("barelycore-material-conflict");
        Path language = root.resolve("assets/examplemod/lang/en_us.json");
        Files.createDirectories(language.getParent());
        Files.writeString(language, "{\"item.examplemod.tin\":\"Different Name\"}");

        assertThrows(IOException.class, () -> MaterialAssets.install(root,
                List.of(new MaterialItem("examplemod", "tin", "Tin", MaterialForm.INGOT, 0xAABBCC))));
        assertFalse(Files.exists(root.resolve("assets/examplemod/textures/item/tin.png")));
    }

    @Test
    void blockFormsGetBlockTextureModelBlockstateAndBlockName() {
        MaterialItem block = new MaterialItem("examplemod", "tin_block", "Block of Tin", MaterialForm.STORAGE_BLOCK, 0xAABBCC);
        assertTrue(MaterialForm.STORAGE_BLOCK.isBlock());
        assertFalse(MaterialForm.INGOT.isBlock());
        assertFalse(MaterialForm.GEAR.isBlock());
        Map<String, byte[]> assets = MaterialAssets.create(block).stream().collect(Collectors.toMap(MaterialAsset::path, MaterialAsset::contents));
        assertEquals(5, assets.size());
        assertTrue(assets.containsKey("assets/examplemod/textures/block/tin_block.png"));
        assertEquals("{\"parent\":\"minecraft:block/cube_all\",\"textures\":{\"all\":\"examplemod:block/tin_block\"}}",
            text(assets, "assets/examplemod/models/block/tin_block.json"));
        assertEquals("{\"variants\":{\"\":{\"model\":\"examplemod:block/tin_block\"}}}",
            text(assets, "assets/examplemod/blockstates/tin_block.json"));
        assertEquals("{\"model\":{\"type\":\"minecraft:model\",\"model\":\"examplemod:block/tin_block\"}}",
            text(assets, "assets/examplemod/items/tin_block.json"));
        assertEquals("Block of Tin", JsonParser.parseString(text(assets, "assets/examplemod/lang/en_us.json")).getAsJsonObject()
                .get("block.examplemod.tin_block").getAsString());
    }

    @Test
    void installCanRegenerateWhenAskedToReplace() throws IOException {
        Path root = Files.createTempDirectory("barelycore-material-replace");
        MaterialAssets.install(root, List.of(new MaterialItem("examplemod", "tin", "Tin", MaterialForm.INGOT, 0xAABBCC)));
        Path language = root.resolve("assets/examplemod/lang/en_us.json");
        var names = JsonParser.parseString(Files.readString(language)).getAsJsonObject();
        names.addProperty("item.examplemod.other", "Other");
        Files.writeString(language, names.toString());
        byte[] before = Files.readAllBytes(root.resolve("assets/examplemod/textures/item/tin.png"));

        MaterialAssets.install(root, List.of(new MaterialItem("examplemod", "tin", "Tin Ingot", MaterialForm.INGOT, 0x112233)), true);

        var after = JsonParser.parseString(Files.readString(language)).getAsJsonObject();
        assertEquals("Tin Ingot", after.get("item.examplemod.tin").getAsString());
        assertEquals("Other", after.get("item.examplemod.other").getAsString());
        assertFalse(java.util.Arrays.equals(before, Files.readAllBytes(root.resolve("assets/examplemod/textures/item/tin.png"))));
        try (var paths = Files.walk(root)) {
            assertEquals(4, paths.filter(Files::isRegularFile).count());
        }
    }

    @Test
    void saplingUsesCrossModelAndAnimatedEffectsEmitMcmeta() {
        MaterialItem sapling = new MaterialItem("examplemod", "ember_sapling", "Ember Sapling", MaterialForm.SAPLING, 0xF0AA32);
        Map<String, byte[]> saplingAssets = MaterialAssets.create(sapling).stream()
                .collect(Collectors.toMap(MaterialAsset::path, MaterialAsset::contents));
        assertTrue(MaterialForm.SAPLING.isBlock());
        assertTrue(MaterialForm.SAPLING.isCrossBlock());
        assertEquals("{\"parent\":\"minecraft:block/cross\",\"textures\":{\"cross\":\"examplemod:block/ember_sapling\"}}",
                text(saplingAssets, "assets/examplemod/models/block/ember_sapling.json"));
        assertEquals("{\"parent\":\"minecraft:item/generated\",\"textures\":{\"layer0\":\"examplemod:block/ember_sapling\"}}",
                text(saplingAssets, "assets/examplemod/models/item/ember_sapling.json"));
        assertEquals("{\"model\":{\"type\":\"minecraft:model\",\"model\":\"examplemod:item/ember_sapling\"}}",
                text(saplingAssets, "assets/examplemod/items/ember_sapling.json"));

        MaterialItem sparkling = new MaterialItem("examplemod", "voltite_crystal", "Voltite Crystal", MaterialForm.CRYSTAL, 0x40D472)
                .withEffect(MaterialEffect.SPARKLE);
        Map<String, byte[]> sparklingAssets = MaterialAssets.create(sparkling).stream()
                .collect(Collectors.toMap(MaterialAsset::path, MaterialAsset::contents));
        assertEquals("{\"animation\":{\"frametime\":3}}",
                text(sparklingAssets, "assets/examplemod/textures/item/voltite_crystal.png.mcmeta"));
    }

    @Test
    void logFormsUseCubeColumnWithTopTextureAndSupportVariantsAndAnimation() {
        MaterialItem log = new MaterialItem("examplemod", "arcane_log", "Arcane Log", MaterialForm.LOG, 0x284754)
                .withSecondaryColor(0x4AC2CC)
                .withVariant(2)
                .withEffect(MaterialEffect.PULSE);
        Map<String, byte[]> logAssets = MaterialAssets.create(log).stream()
                .collect(Collectors.toMap(MaterialAsset::path, MaterialAsset::contents));
        assertTrue(MaterialForm.LOG.isColumnBlock());
        assertTrue(MaterialForm.STRIPPED_LOG.isColumnBlock());
        assertFalse(MaterialForm.PLANKS.isColumnBlock());
        assertTrue(logAssets.containsKey("assets/examplemod/textures/block/arcane_log.png"));
        assertTrue(logAssets.containsKey("assets/examplemod/textures/block/arcane_log_top.png"));
        assertTrue(logAssets.containsKey("assets/examplemod/textures/block/arcane_log.png.mcmeta"));
        assertTrue(logAssets.containsKey("assets/examplemod/textures/block/arcane_log_top.png.mcmeta"));
        assertEquals("{\"parent\":\"minecraft:block/cube_column\",\"textures\":{\"end\":\"examplemod:block/arcane_log_top\",\"side\":\"examplemod:block/arcane_log\"}}",
                text(logAssets, "assets/examplemod/models/block/arcane_log.json"));
        assertEquals("{\"variants\":{\"\":{\"model\":\"examplemod:block/arcane_log\"}}}",
                text(logAssets, "assets/examplemod/blockstates/arcane_log.json"));
    }

    private static String text(Map<String, byte[]> assets, String path) {
        return new String(assets.get(path), StandardCharsets.UTF_8);
    }
}
