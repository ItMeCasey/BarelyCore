package com.itmecasey.barelycore.api.flora;

import com.itmecasey.barelycore.api.material.MaterialEffect;
import com.itmecasey.barelycore.api.material.MaterialItem;
import java.util.Map;
import java.util.Objects;

/** Immutable specification for a custom crop with optional per-stage texture/effect overrides and custom seed. */
public record CropSpec(
        String namespace,
        String id,
        String displayName,
        CropStyle style,
        int foliageColor,
        int cropColor,
        int stages,
        int maxAge,
        PlantModel modelType,
        String seedId,
        String seedDisplayName,
        int seedVariant,
        int seedColor,
        int seedSecondaryColor,
        MaterialEffect seedEffect,
        TextureSource customSeed,
        String dropItem,
        int dropMin,
        int dropMax,
        Map<Integer, TextureSource> stageTextures,
        Map<Integer, MaterialEffect> stageEffects,
        BiomeSpawn biomeSpawn
) {
    public CropSpec {
        FloraIds.validateNamespace(namespace);
        FloraIds.validateId(id, "id");
        FloraIds.validateDisplayName(displayName);
        Objects.requireNonNull(style, "style");
        FloraIds.validateRgb(foliageColor, "foliageColor");
        FloraIds.validateRgb(cropColor, "cropColor");
        if (stages < 1) throw new IllegalArgumentException("stages must be >= 1");
        if (maxAge < 0) throw new IllegalArgumentException("maxAge must be >= 0");
        Objects.requireNonNull(modelType, "modelType");
        FloraIds.validateId(seedId, "seedId");
        FloraIds.validateDisplayName(seedDisplayName);
        FloraIds.validateRgb(seedColor, "seedColor");
        if (seedSecondaryColor != MaterialItem.NO_SECONDARY_COLOR) {
            FloraIds.validateRgb(seedSecondaryColor, "seedSecondaryColor");
        }
        Objects.requireNonNull(seedEffect, "seedEffect");
        Objects.requireNonNull(dropItem, "dropItem");
        if (dropItem.isBlank()) throw new IllegalArgumentException("dropItem must not be blank");
        if (dropMin < 0 || dropMax < dropMin) {
            throw new IllegalArgumentException("Invalid drop count range: " + dropMin + ".." + dropMax);
        }
        stageTextures = Map.copyOf(Objects.requireNonNull(stageTextures, "stageTextures"));
        stageEffects = Map.copyOf(Objects.requireNonNull(stageEffects, "stageEffects"));
    }

    /** Maps a blockstate {@code age} value ({@code 0..maxAge}) onto a visual stage index ({@code 0..stages-1}). */
    public int visualStageForAge(int age) {
        if (maxAge <= 0 || stages <= 1) return 0;
        int clamped = Math.max(0, Math.min(maxAge, age));
        return Math.min(stages - 1, (int) Math.floor((clamped * (double) (stages - 1)) / maxAge + 0.0001));
    }
}
