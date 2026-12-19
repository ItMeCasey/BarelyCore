package com.itmecasey.barelycore.api.flora;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.itmecasey.barelycore.api.material.MaterialAsset;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Generates Minecraft 26.3+ worldgen features, placed features, and NeoForge/Forge biome modifiers
 * for {@link TreeSpec}, {@link CropSpec}, {@link PlantSpec}, and {@link FlowerSpec}.
 *
 * <p>On Fabric, {@code BarelyCoreFlora.register(spec)} automatically attaches the generated placed feature
 * to biomes at runtime through {@code Platform.addBiomeFeature}.</p>
 */
public final class FloraWorldgen {
    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().setPrettyPrinting().create();

    private FloraWorldgen() { }

    /**
     * Always emits the tree feature JSON (required for planting/bone-mealing the sapling's {@code TreeGrower}).
     * When {@link TreeSpec#biomeSpawn()} is set, also emits {@code placed_feature} and NeoForge/Forge biome modifiers.
     */
    public static List<MaterialAsset> create(TreeSpec spec) {
        Objects.requireNonNull(spec, "spec");
        String ns = spec.namespace();
        String featureId = spec.featureId();
        Map<String, Object> files = new LinkedHashMap<>();
        files.put("data/" + ns + "/worldgen/feature/" + featureId + ".json", treeFeature(spec));

        BiomeSpawn spawn = spec.biomeSpawn();
        if (spawn != null) {
            files.put("data/" + ns + "/worldgen/placed_feature/" + featureId + ".json",
                    treePlacedFeature(ns + ":" + featureId, ns + ":" + spec.saplingId(), spawn));
            addBiomeModifiers(files, ns, featureId, spawn);
        }
        return toAssets(files);
    }

    /** Emits wild mature crop patch worldgen + biome modifiers when {@link CropSpec#biomeSpawn()} is set. */
    public static List<MaterialAsset> create(CropSpec spec) {
        Objects.requireNonNull(spec, "spec");
        BiomeSpawn spawn = spec.biomeSpawn();
        if (spawn == null) return List.of();
        String ns = spec.namespace();
        String featureId = spec.id() + "_patch";
        Map<String, Object> toPlace = new LinkedHashMap<>();
        toPlace.put("id", ns + ":" + spec.id());
        toPlace.put("properties", Map.of("age", String.valueOf(spec.maxAge())));
        return patchAssets(ns, featureId, toPlace, spawn);
    }

    /** Emits wild plant patch worldgen + biome modifiers when {@link PlantSpec#biomeSpawn()} is set. */
    public static List<MaterialAsset> create(PlantSpec spec) {
        Objects.requireNonNull(spec, "spec");
        BiomeSpawn spawn = spec.biomeSpawn();
        if (spawn == null) return List.of();
        String ns = spec.namespace();
        String featureId = spec.id() + "_patch";
        return patchAssets(ns, featureId, ns + ":" + spec.id(), spawn);
    }

    /** Emits wild flower patch worldgen + biome modifiers when {@link FlowerSpec#biomeSpawn()} is set. */
    public static List<MaterialAsset> create(FlowerSpec spec) {
        Objects.requireNonNull(spec, "spec");
        BiomeSpawn spawn = spec.biomeSpawn();
        if (spawn == null) return List.of();
        String ns = spec.namespace();
        String featureId = spec.id() + "_patch";
        return patchAssets(ns, featureId, ns + ":" + spec.id(), spawn);
    }

    /** Installs generated worldgen JSON files beneath {@code resourcesRoot}. */
    public static void install(Path resourcesRoot, List<MaterialAsset> assets, boolean replaceExisting) throws IOException {
        FloraAssets.install(resourcesRoot, assets, replaceExisting);
    }

    private static List<MaterialAsset> patchAssets(String ns, String featureId, Object toPlace, BiomeSpawn spawn) {
        Map<String, Object> files = new LinkedHashMap<>();
        Map<String, Object> feature = new LinkedHashMap<>();
        feature.put("type", "minecraft:simple_block");
        feature.put("to_place", toPlace);
        files.put("data/" + ns + "/worldgen/feature/" + featureId + ".json", feature);
        files.put("data/" + ns + "/worldgen/placed_feature/" + featureId + ".json",
                patchPlacedFeature(ns + ":" + featureId, spawn));
        addBiomeModifiers(files, ns, featureId, spawn);
        return toAssets(files);
    }

    private static Map<String, Object> treeFeature(TreeSpec spec) {
        String ns = spec.namespace();
        Map<String, Object> trunkProvider = new LinkedHashMap<>();
        trunkProvider.put("id", ns + ":" + spec.logId());
        trunkProvider.put("properties", Map.of("axis", "y"));

        Map<String, Object> foliageProvider = new LinkedHashMap<>();
        foliageProvider.put("id", ns + ":" + spec.leavesId());
        foliageProvider.put("properties", Map.of("distance", "7", "persistent", "false", "waterlogged", "false"));

        Map<String, Object> tree = new LinkedHashMap<>();
        tree.put("type", "minecraft:tree");
        tree.put("below_trunk_provider", "minecraft:soil_beneath_tree");
        tree.put("decorators", List.of());
        tree.put("foliage_placer", foliagePlacer(spec.canopy()));
        tree.put("foliage_provider", foliageProvider);
        tree.put("ignore_vines", true);
        tree.put("minimum_size", minimumSize(spec.canopy()));
        tree.put("trunk_placer", trunkPlacer(spec.canopy(), spec.baseHeight(), spec.heightRand()));
        tree.put("trunk_provider", trunkProvider);
        return tree;
    }

    private static Map<String, Object> trunkPlacer(TreeCanopy canopy, int baseHeight, int heightRand) {
        return switch (canopy) {
            case ACACIA -> Map.of(
                    "type", "minecraft:forking_trunk_placer",
                    "base_height", baseHeight,
                    "height_rand_a", heightRand,
                    "height_rand_b", 2);
            case CHERRY -> {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("type", "minecraft:cherry_trunk_placer");
                m.put("base_height", Math.max(6, baseHeight));
                m.put("height_rand_a", Math.max(1, heightRand));
                m.put("height_rand_b", 0);
                m.put("branch_count", Map.of("type", "minecraft:weighted_list", "distribution", List.of(
                        Map.of("data", 1, "weight", 1),
                        Map.of("data", 2, "weight", 1),
                        Map.of("data", 3, "weight", 1))));
                m.put("branch_horizontal_length", uniform(2, 4));
                m.put("branch_start_offset_from_top", Map.of("min_inclusive", -4, "max_inclusive", -3));
                m.put("branch_end_offset_from_top", uniform(-1, 0));
                yield m;
            }
            case SPRUCE -> Map.of(
                    "type", "minecraft:straight_trunk_placer",
                    "base_height", baseHeight,
                    "height_rand_a", heightRand,
                    "height_rand_b", 1);
            default -> Map.of(
                    "type", "minecraft:straight_trunk_placer",
                    "base_height", baseHeight,
                    "height_rand_a", heightRand,
                    "height_rand_b", 0);
        };
    }

    private static Map<String, Object> foliagePlacer(TreeCanopy canopy) {
        return switch (canopy) {
            case SPRUCE -> Map.of(
                    "type", "minecraft:spruce_foliage_placer",
                    "radius", uniform(2, 3),
                    "offset", uniform(0, 2),
                    "trunk_height", uniform(1, 2));
            case ACACIA -> Map.of(
                    "type", "minecraft:acacia_foliage_placer",
                    "radius", 2,
                    "offset", 0);
            case CHERRY -> Map.of(
                    "type", "minecraft:cherry_foliage_placer",
                    "radius", 4,
                    "offset", 0,
                    "height", 5,
                    "wide_bottom_layer_hole_chance", 0.25,
                    "corner_hole_chance", 0.25,
                    "hanging_leaves_chance", 0.16666667,
                    "hanging_leaves_extension_chance", 0.33333334);
            default -> Map.of(
                    "type", "minecraft:blob_foliage_placer",
                    "radius", 2,
                    "offset", 0,
                    "height", 3);
        };
    }

    private static Map<String, Object> minimumSize(TreeCanopy canopy) {
        return switch (canopy) {
            case SPRUCE -> Map.of("type", "minecraft:two_layers_feature_size", "limit", 2, "upper_size", 2);
            case ACACIA, CHERRY -> Map.of("type", "minecraft:two_layers_feature_size", "upper_size", 2);
            default -> Map.of("type", "minecraft:two_layers_feature_size");
        };
    }

    private static Map<String, Object> treePlacedFeature(String featureRef, String saplingRef, BiomeSpawn spawn) {
        List<Object> placement = new ArrayList<>();
        if (spawn.rarity() > 1) {
            placement.add(Map.of("type", "minecraft:rarity_filter", "chance", spawn.rarity()));
        }
        if (spawn.extraCount() > 0 && spawn.extraChance() > 0f) {
            int extraW = Math.max(1, Math.round(spawn.extraChance() * 100));
            int baseW = Math.max(1, 100 - extraW);
            placement.add(Map.of("type", "minecraft:count", "count", Map.of(
                    "type", "minecraft:weighted_list",
                    "distribution", List.of(
                            Map.of("data", spawn.count(), "weight", baseW),
                            Map.of("data", spawn.count() + spawn.extraCount(), "weight", extraW)))));
        } else {
            placement.add(Map.of("type", "minecraft:count", "count", Math.max(1, spawn.count())));
        }
        placement.add(Map.of("type", "minecraft:in_square"));
        placement.add(Map.of("type", "minecraft:surface_water_depth_filter", "max_water_depth", 0));
        placement.add(Map.of("type", "minecraft:heightmap", "heightmap", "OCEAN_FLOOR"));
        placement.add(Map.of("type", "minecraft:block_predicate_filter",
                "predicate", Map.of("type", "minecraft:would_survive", "state", saplingRef)));
        placement.add(Map.of("type", "minecraft:biome"));
        return Map.of("feature", featureRef, "placement", placement);
    }

    private static Map<String, Object> patchPlacedFeature(String featureRef, BiomeSpawn spawn) {
        List<Object> placement = new ArrayList<>();
        if (spawn.rarity() > 1) {
            placement.add(Map.of("type", "minecraft:rarity_filter", "chance", spawn.rarity()));
        }
        placement.add(Map.of("type", "minecraft:in_square"));
        placement.add(Map.of("type", "minecraft:heightmap", "heightmap", "MOTION_BLOCKING"));
        placement.add(Map.of("type", "minecraft:biome"));
        placement.add(Map.of("type", "minecraft:count", "count", Math.max(1, spawn.count())));
        placement.add(Map.of("type", "minecraft:offset",
                "x", trapezoid(spawn.spreadXZ()),
                "y", trapezoid(spawn.spreadY()),
                "z", trapezoid(spawn.spreadXZ())));
        placement.add(Map.of("type", "minecraft:block_predicate_filter",
                "predicate", Map.of("type", "minecraft:matching_block_tag", "tag", "minecraft:air")));
        return Map.of("feature", featureRef, "placement", placement);
    }

    private static void addBiomeModifiers(Map<String, Object> files, String ns, String featureId, BiomeSpawn spawn) {
        Object biomes = spawn.biomes().size() == 1 ? spawn.biomes().get(0) : spawn.biomes();
        String ref = ns + ":" + featureId;
        files.put("data/" + ns + "/neoforge/biome_modifier/add_" + featureId + ".json",
                biomeModifier("neoforge:add_features", biomes, ref));
        files.put("data/" + ns + "/forge/biome_modifier/add_" + featureId + ".json",
                biomeModifier("forge:add_features", biomes, ref));
    }

    private static Map<String, Object> biomeModifier(String type, Object biomes, String featureRef) {
        Map<String, Object> mod = new LinkedHashMap<>();
        mod.put("type", type);
        mod.put("biomes", biomes);
        mod.put("features", featureRef);
        mod.put("step", "vegetal_decoration");
        return mod;
    }

    private static Map<String, Object> uniform(int min, int max) {
        return Map.of("type", "minecraft:uniform", "min_inclusive", min, "max_inclusive", max);
    }

    private static Map<String, Object> trapezoid(int spread) {
        return Map.of("type", "minecraft:trapezoid", "min", -spread, "max", spread, "plateau", 0);
    }

    private static List<MaterialAsset> toAssets(Map<String, Object> files) {
        List<MaterialAsset> assets = new ArrayList<>(files.size());
        files.forEach((path, value) -> assets.add(
                new MaterialAsset(path, GSON.toJson(value).getBytes(StandardCharsets.UTF_8))));
        return List.copyOf(assets);
    }
}
