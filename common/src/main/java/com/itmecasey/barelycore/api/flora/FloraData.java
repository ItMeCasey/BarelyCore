package com.itmecasey.barelycore.api.flora;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.itmecasey.barelycore.api.material.MaterialAsset;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Generates data pack files (loot tables, tags, and basic recipes) in the Minecraft 26.x format for
 * {@link TreeSpec}, {@link CropSpec}, {@link PlantSpec}, and {@link FlowerSpec}.
 */
public final class FloraData {
    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().setPrettyPrinting().create();

    private FloraData() { }

    public static List<MaterialAsset> create(TreeSpec spec) {
        Objects.requireNonNull(spec, "spec");
        String ns = spec.namespace();
        Map<String, Object> files = new LinkedHashMap<>();
        Map<String, Set<String>> tags = new LinkedHashMap<>();

        String log = ns + ":" + spec.logId();
        String strippedLog = ns + ":" + spec.strippedLogId();
        String planks = ns + ":" + spec.planksId();
        String leaves = ns + ":" + spec.leavesId();
        String sapling = ns + ":" + spec.saplingId();

        files.put("data/" + ns + "/loot_table/blocks/" + spec.logId() + ".json", selfDrop(log));
        files.put("data/" + ns + "/loot_table/blocks/" + spec.strippedLogId() + ".json", selfDrop(strippedLog));
        files.put("data/" + ns + "/loot_table/blocks/" + spec.planksId() + ".json", selfDrop(planks));
        files.put("data/" + ns + "/loot_table/blocks/" + spec.saplingId() + ".json", selfDrop(sapling));
        files.put("data/" + ns + "/loot_table/blocks/" + spec.leavesId() + ".json", leavesDrop(sapling));

        addTag(tags, "data/minecraft/tags/block/logs.json", log);
        addTag(tags, "data/minecraft/tags/block/logs.json", strippedLog);
        addTag(tags, "data/minecraft/tags/item/logs.json", log);
        addTag(tags, "data/minecraft/tags/item/logs.json", strippedLog);
        addTag(tags, "data/minecraft/tags/block/planks.json", planks);
        addTag(tags, "data/minecraft/tags/item/planks.json", planks);
        addTag(tags, "data/minecraft/tags/block/leaves.json", leaves);
        addTag(tags, "data/minecraft/tags/item/leaves.json", leaves);
        addTag(tags, "data/minecraft/tags/block/saplings.json", sapling);
        addTag(tags, "data/minecraft/tags/item/saplings.json", sapling);

        addTag(tags, "data/minecraft/tags/block/mineable/axe.json", log);
        addTag(tags, "data/minecraft/tags/block/mineable/axe.json", strippedLog);
        addTag(tags, "data/minecraft/tags/block/mineable/axe.json", planks);
        addTag(tags, "data/minecraft/tags/block/mineable/hoe.json", leaves);

        files.put("data/" + ns + "/recipe/" + spec.planksId() + "_from_log.json",
                shapeless("building", List.of(log), planks, 4));
        return finalizeAssets(files, tags);
    }

    public static List<MaterialAsset> create(CropSpec spec) {
        Objects.requireNonNull(spec, "spec");
        String ns = spec.namespace();
        Map<String, Object> files = new LinkedHashMap<>();
        Map<String, Set<String>> tags = new LinkedHashMap<>();

        String crop = ns + ":" + spec.id();
        String seed = ns + ":" + spec.seedId();

        files.put("data/" + ns + "/loot_table/blocks/" + spec.id() + ".json",
                cropDrop(crop, spec.maxAge(), spec.dropItem(), spec.dropMin(), spec.dropMax(), seed));
        addTag(tags, "data/minecraft/tags/block/crops.json", crop);
        addTag(tags, "data/c/tags/item/seeds.json", seed);
        return finalizeAssets(files, tags);
    }

    public static List<MaterialAsset> create(PlantSpec spec) {
        Objects.requireNonNull(spec, "spec");
        String ns = spec.namespace();
        Map<String, Object> files = new LinkedHashMap<>();
        files.put("data/" + ns + "/loot_table/blocks/" + spec.id() + ".json", selfDrop(ns + ":" + spec.id()));
        return finalizeAssets(files, Map.of());
    }

    public static List<MaterialAsset> create(FlowerSpec spec) {
        Objects.requireNonNull(spec, "spec");
        String ns = spec.namespace();
        Map<String, Object> files = new LinkedHashMap<>();
        Map<String, Set<String>> tags = new LinkedHashMap<>();

        String flower = ns + ":" + spec.id();
        files.put("data/" + ns + "/loot_table/blocks/" + spec.id() + ".json", selfDrop(flower));
        if (spec.potted()) {
            files.put("data/" + ns + "/loot_table/blocks/potted_" + spec.id() + ".json", pottedDrop(flower));
        }
        addTag(tags, "data/minecraft/tags/block/flowers.json", flower);
        addTag(tags, "data/minecraft/tags/item/flowers.json", flower);
        addTag(tags, "data/minecraft/tags/block/small_flowers.json", flower);
        addTag(tags, "data/minecraft/tags/item/small_flowers.json", flower);
        if (spec.dyeOutput() != null) {
            files.put("data/" + ns + "/recipe/" + spec.id() + "_to_dye.json",
                    shapeless("misc", List.of(flower), spec.dyeOutput(), 1));
        }
        return finalizeAssets(files, tags);
    }

    /** Installs generated flora data files beneath {@code resourcesRoot}, merging existing tag files. */
    public static void install(Path resourcesRoot, List<MaterialAsset> assets, boolean replaceExisting) throws IOException {
        FloraAssets.install(resourcesRoot, assets, replaceExisting);
    }

    private static void addTag(Map<String, Set<String>> tags, String path, String value) {
        tags.computeIfAbsent(path, ignored -> new LinkedHashSet<>()).add(value);
    }

    private static List<MaterialAsset> finalizeAssets(Map<String, Object> files, Map<String, Set<String>> tags) {
        tags.forEach((path, values) -> {
            Map<String, Object> tag = new LinkedHashMap<>();
            tag.put("values", List.copyOf(values));
            files.put(path, tag);
        });
        List<MaterialAsset> assets = new ArrayList<>(files.size());
        files.forEach((path, value) -> assets.add(
                new MaterialAsset(path, GSON.toJson(value).getBytes(StandardCharsets.UTF_8))));
        return List.copyOf(assets);
    }

    private static Map<String, Object> selfDrop(String id) {
        Map<String, Object> entry = Map.of("type", "minecraft:item", "name", id);
        Map<String, Object> pool = Map.of(
                "rolls", 1,
                "entries", List.of(entry),
                "conditions", List.of(Map.of("condition", "minecraft:survives_explosion")));
        return Map.of("type", "minecraft:block", "pools", List.of(pool));
    }

    private static Map<String, Object> pottedDrop(String flowerId) {
        Map<String, Object> potPool = Map.of(
                "rolls", 1,
                "entries", List.of(Map.of("type", "minecraft:item", "name", "minecraft:flower_pot")),
                "conditions", List.of(Map.of("condition", "minecraft:survives_explosion")));
        Map<String, Object> flowerPool = Map.of(
                "rolls", 1,
                "entries", List.of(Map.of("type", "minecraft:item", "name", flowerId)),
                "conditions", List.of(Map.of("condition", "minecraft:survives_explosion")));
        return Map.of("type", "minecraft:block", "pools", List.of(potPool, flowerPool));
    }

    private static Map<String, Object> leavesDrop(String saplingId) {
        Map<String, Object> entry = Map.of(
                "type", "minecraft:item",
                "name", saplingId,
                "conditions", List.of(Map.of("condition", "minecraft:random_chance", "chance", 0.05)));
        Map<String, Object> pool = Map.of(
                "rolls", 1,
                "entries", List.of(entry),
                "conditions", List.of(Map.of("condition", "minecraft:survives_explosion")));
        return Map.of("type", "minecraft:block", "pools", List.of(pool));
    }

    private static Map<String, Object> cropDrop(String cropBlockId, int maxAge, String dropItem, int min, int max, String seedId) {
        Map<String, Object> ageCondition = Map.of(
                "condition", "minecraft:block_state_property",
                "block", cropBlockId,
                "properties", Map.of("age", String.valueOf(maxAge)));
        Map<String, Object> harvestEntry = new LinkedHashMap<>();
        harvestEntry.put("type", "minecraft:item");
        harvestEntry.put("name", dropItem);
        harvestEntry.put("conditions", List.of(ageCondition));
        if (max > min) {
            harvestEntry.put("functions", List.of(Map.of(
                    "function", "minecraft:set_count",
                    "count", Map.of("type", "minecraft:uniform", "min", min, "max", max))));
        } else if (min != 1) {
            harvestEntry.put("functions", List.of(Map.of("function", "minecraft:set_count", "count", min)));
        }
        Map<String, Object> harvestPool = Map.of("rolls", 1, "entries", List.of(harvestEntry));
        Map<String, Object> seedPool = Map.of(
                "rolls", 1,
                "entries", List.of(Map.of("type", "minecraft:item", "name", seedId)));
        return Map.of("type", "minecraft:block", "pools", List.of(harvestPool, seedPool));
    }

    private static Map<String, Object> shapeless(String category, List<String> ingredients, String resultId, int count) {
        Map<String, Object> recipe = new LinkedHashMap<>();
        recipe.put("type", "minecraft:crafting_shapeless");
        recipe.put("category", category);
        recipe.put("ingredients", ingredients);
        recipe.put("result", Map.of("id", resultId, "count", count));
        return recipe;
    }
}
