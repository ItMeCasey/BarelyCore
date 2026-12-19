package com.itmecasey.barelycore.api.flora;

import java.util.List;
import java.util.Objects;

/**
 * Natural biome worldgen placement settings for trees, wild crops, plants, and flowers.
 * Each biome entry is either a biome tag (prefixed with {@code #}, e.g. {@code "#minecraft:is_forest"})
 * or a biome ID (e.g. {@code "minecraft:plains"}).
 */
public record BiomeSpawn(
        List<String> biomes,
        int rarity,
        int count,
        float extraChance,
        int extraCount,
        int spreadXZ,
        int spreadY
) {
    public BiomeSpawn {
        Objects.requireNonNull(biomes, "biomes");
        if (biomes.isEmpty()) throw new IllegalArgumentException("biomes must not be empty");
        for (String entry : biomes) {
            if (entry == null || entry.isBlank()) {
                throw new IllegalArgumentException("Biome entry must not be blank");
            }
        }
        biomes = List.copyOf(biomes);
        if (rarity < 1) throw new IllegalArgumentException("rarity must be >= 1");
        if (count < 0) throw new IllegalArgumentException("count must be >= 0");
        if (extraChance < 0f || extraChance > 1f) {
            throw new IllegalArgumentException("extraChance must be in [0, 1]");
        }
        if (extraCount < 0) throw new IllegalArgumentException("extraCount must be >= 0");
        if (spreadXZ < 0) throw new IllegalArgumentException("spreadXZ must be >= 0");
        if (spreadY < 0) throw new IllegalArgumentException("spreadY must be >= 0");
    }

    /** Default patch spawn settings for wild crops, plants, and flowers ({@code rarity=16, count=32, spread=7x3}). */
    public static BiomeSpawn inBiomes(String... biomes) {
        return new BiomeSpawn(List.of(biomes), 16, 32, 0f, 0, 7, 3);
    }

    /** Default sparse tree spawn settings ({@code rarity=1, count=0, extraChance=0.1f, extraCount=1}). */
    public static BiomeSpawn treesInBiomes(String... biomes) {
        return new BiomeSpawn(List.of(biomes), 1, 0, 0.1f, 1, 0, 0);
    }

    /** Returns a copy with a {@code 1/rarity} chunk rarity filter. */
    public BiomeSpawn rarity(int rarity) {
        return new BiomeSpawn(biomes, rarity, count, extraChance, extraCount, spreadXZ, spreadY);
    }

    /** Returns a copy with base tree count per chunk or patch placement tries. */
    public BiomeSpawn count(int count) {
        return new BiomeSpawn(biomes, rarity, count, extraChance, extraCount, spreadXZ, spreadY);
    }

    /** Returns a copy with {@code count_extra} tree bonus settings. */
    public BiomeSpawn extra(float chance, int extraCount) {
        return new BiomeSpawn(biomes, rarity, count, chance, extraCount, spreadXZ, spreadY);
    }

    /** Returns a copy with trapezoid patch spread distances. */
    public BiomeSpawn spread(int spreadXZ, int spreadY) {
        return new BiomeSpawn(biomes, rarity, count, extraChance, extraCount, spreadXZ, spreadY);
    }
}
