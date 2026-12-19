package com.itmecasey.barelycore.api.material;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Generates Minecraft 26.3+ ore vein worldgen JSONs ({@code worldgen/feature}, {@code worldgen/placed_feature},
 * and NeoForge/Forge {@code biome_modifier} files in {@code underground_ores}).
 * On Fabric, call {@code BarelyCoreFlora.registerOreSpawn(id, spawn)} during mod construction.
 */
public final class OreWorldgen {
    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().setPrettyPrinting().create();

    private OreWorldgen() { }

    public static Builder builder(String namespace, String featureId) {
        return new Builder(namespace, featureId);
    }

    public static List<MaterialAsset> create(OreSpec spec) {
        Objects.requireNonNull(spec, "spec");
        String ns = spec.namespace();
        String id = spec.featureId();
        Map<String, Object> files = new LinkedHashMap<>();

        List<Object> targets = new ArrayList<>();
        if (spec.stoneOre() != null) {
            targets.add(Map.of("target", Map.of("predicate_type", "minecraft:tag_match", "tag", "minecraft:stone_ore_replaceables"),
                    "state", spec.stoneOre()));
        }
        if (spec.deepslateOre() != null) {
            targets.add(Map.of("target", Map.of("predicate_type", "minecraft:tag_match", "tag", "minecraft:deepslate_ore_replaceables"),
                    "state", spec.deepslateOre()));
        }
        if (spec.netherOre() != null) {
            targets.add(Map.of("target", Map.of("predicate_type", "minecraft:tag_match", "tag", "minecraft:base_stone_nether"),
                    "state", spec.netherOre()));
        }
        if (spec.endOre() != null) {
            targets.add(Map.of("target", Map.of("predicate_type", "minecraft:block_match", "block", "minecraft:end_stone"),
                    "state", spec.endOre()));
        }
        if (targets.isEmpty()) throw new IllegalArgumentException("OreSpec must specify at least one target ore block");

        Map<String, Object> feature = new LinkedHashMap<>();
        feature.put("type", "minecraft:ore");
        feature.put("size", spec.veinSize());
        feature.put("discard_chance_on_air_exposure", spec.discardChanceOnAirExposure());
        feature.put("targets", targets);
        files.put("data/" + ns + "/worldgen/feature/" + id + ".json", feature);

        Map<String, Object> height = Map.of(
                "type", spec.triangle() ? "minecraft:trapezoid" : "minecraft:uniform",
                "min_inclusive", Map.of("absolute", spec.minY()),
                "max_inclusive", Map.of("absolute", spec.maxY()));
        List<Object> placement = List.of(
                Map.of("type", "minecraft:count", "count", spec.veinsPerChunk()),
                Map.of("type", "minecraft:in_square"),
                Map.of("type", "minecraft:height_range", "height", height),
                Map.of("type", "minecraft:biome"));
        files.put("data/" + ns + "/worldgen/placed_feature/" + id + ".json",
                Map.of("feature", ns + ":" + id, "placement", placement));

        Object biomes = spec.biomes().size() == 1 ? spec.biomes().get(0) : spec.biomes();
        files.put("data/" + ns + "/neoforge/biome_modifier/add_" + id + ".json",
                biomeModifier("neoforge:add_features", biomes, ns + ":" + id));
        files.put("data/" + ns + "/forge/biome_modifier/add_" + id + ".json",
                biomeModifier("forge:add_features", biomes, ns + ":" + id));

        List<MaterialAsset> assets = new ArrayList<>(files.size());
        files.forEach((path, value) -> assets.add(
                new MaterialAsset(path, GSON.toJson(value).getBytes(StandardCharsets.UTF_8))));
        return List.copyOf(assets);
    }

    private static Map<String, Object> biomeModifier(String type, Object biomes, String featureRef) {
        Map<String, Object> mod = new LinkedHashMap<>();
        mod.put("type", type);
        mod.put("biomes", biomes);
        mod.put("features", featureRef);
        mod.put("step", "underground_ores");
        return mod;
    }

    public record OreSpec(
            String namespace,
            String featureId,
            String stoneOre,
            String deepslateOre,
            String netherOre,
            String endOre,
            int veinSize,
            int veinsPerChunk,
            int minY,
            int maxY,
            boolean triangle,
            float discardChanceOnAirExposure,
            List<String> biomes
    ) {
        public OreSpec {
            Objects.requireNonNull(namespace, "namespace");
            Objects.requireNonNull(featureId, "featureId");
            if (veinSize < 1) throw new IllegalArgumentException("veinSize must be >= 1");
            if (veinsPerChunk < 1) throw new IllegalArgumentException("veinsPerChunk must be >= 1");
            if (maxY < minY) throw new IllegalArgumentException("maxY must be >= minY");
            Objects.requireNonNull(biomes, "biomes");
            if (biomes.isEmpty()) throw new IllegalArgumentException("biomes must not be empty");
            biomes = List.copyOf(biomes);
        }
    }

    public static final class Builder {
        private final String namespace;
        private final String featureId;
        private String stoneOre;
        private String deepslateOre;
        private String netherOre;
        private String endOre;
        private int veinSize = 8;
        private int veinsPerChunk = 8;
        private int minY = -64;
        private int maxY = 64;
        private boolean triangle = true;
        private float discardChanceOnAirExposure;
        private List<String> biomes = List.of("#minecraft:is_overworld");

        private Builder(String namespace, String featureId) {
            this.namespace = Objects.requireNonNull(namespace, "namespace");
            this.featureId = Objects.requireNonNull(featureId, "featureId");
        }

        public Builder stoneOre(String blockId) { this.stoneOre = blockId; return this; }
        public Builder deepslateOre(String blockId) { this.deepslateOre = blockId; return this; }
        public Builder netherOre(String blockId) { this.netherOre = blockId; return this; }
        public Builder endOre(String blockId) { this.endOre = blockId; return this; }
        public Builder veinSize(int size) { this.veinSize = size; return this; }
        public Builder veinsPerChunk(int count) { this.veinsPerChunk = count; return this; }
        public Builder heightRange(int minY, int maxY) { this.minY = minY; this.maxY = maxY; return this; }
        public Builder triangle(boolean triangle) { this.triangle = triangle; return this; }
        public Builder discardOnAirExposure(float chance) { this.discardChanceOnAirExposure = chance; return this; }
        public Builder biomes(String... biomes) { this.biomes = List.of(biomes); return this; }

        public OreSpec build() {
            return new OreSpec(namespace, featureId, stoneOre, deepslateOre, netherOre, endOre,
                    veinSize, veinsPerChunk, minY, maxY, triangle, discardChanceOnAirExposure, biomes);
        }
    }
}
