package com.itmecasey.barelycore.api.flora;

import com.itmecasey.barelycore.api.material.MaterialEffect;
import java.util.Objects;

/** Immutable specification for a custom decorative or harvestable plant block (tuft, fern, mushroom, reed). */
public record PlantSpec(
        String namespace,
        String id,
        String displayName,
        PlantStyle style,
        int primaryColor,
        int secondaryColor,
        MaterialEffect effect,
        TextureSource customTexture,
        BiomeSpawn biomeSpawn
) {
    public PlantSpec {
        FloraIds.validateNamespace(namespace);
        FloraIds.validateId(id, "id");
        FloraIds.validateDisplayName(displayName);
        Objects.requireNonNull(style, "style");
        FloraIds.validateRgb(primaryColor, "primaryColor");
        FloraIds.validateRgb(secondaryColor, "secondaryColor");
        Objects.requireNonNull(effect, "effect");
    }
}
