package com.itmecasey.barelycore.api.flora;

import com.itmecasey.barelycore.api.material.MaterialEffect;
import com.itmecasey.barelycore.api.material.MaterialItem;
import java.util.Objects;

/** Immutable specification for a 3-color custom flower block (stem, petals, and petal accent center). */
public record FlowerSpec(
        String namespace,
        String id,
        String displayName,
        FlowerStyle style,
        int stemColor,
        int petalColor,
        int accentColor,
        boolean potted,
        String dyeOutput,
        MaterialEffect effect,
        TextureSource customTexture,
        BiomeSpawn biomeSpawn
) {
    public FlowerSpec {
        FloraIds.validateNamespace(namespace);
        FloraIds.validateId(id, "id");
        FloraIds.validateDisplayName(displayName);
        Objects.requireNonNull(style, "style");
        FloraIds.validateRgb(stemColor, "stemColor");
        FloraIds.validateRgb(petalColor, "petalColor");
        if (accentColor != MaterialItem.NO_SECONDARY_COLOR) {
            FloraIds.validateRgb(accentColor, "accentColor");
        }
        Objects.requireNonNull(effect, "effect");
        if (dyeOutput != null && dyeOutput.isBlank()) {
            throw new IllegalArgumentException("dyeOutput must not be blank");
        }
    }

    /** Whether an explicit petal accent color was supplied instead of auto-deriving from {@link #petalColor()}. */
    public boolean hasAccentColor() {
        return accentColor != MaterialItem.NO_SECONDARY_COLOR;
    }
}
