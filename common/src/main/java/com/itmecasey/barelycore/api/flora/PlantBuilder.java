package com.itmecasey.barelycore.api.flora;

import com.itmecasey.barelycore.api.material.MaterialEffect;
import java.util.Objects;

/** Fluent builder for {@link PlantSpec} (grass tufts, ferns, mushrooms, reeds/cattails). */
public final class PlantBuilder {
    private final String namespace;
    private final String id;
    private final String displayName;
    private PlantStyle style = PlantStyle.TUFT;
    private int primaryColor = 0x3D9440;
    private int secondaryColor = 0x9ED44E;
    private MaterialEffect effect = MaterialEffect.NONE;
    private TextureSource customTexture;
    private BiomeSpawn biomeSpawn;

    private PlantBuilder(String namespace, String id, String displayName) {
        this.namespace = FloraIds.validateNamespace(namespace);
        this.id = FloraIds.validateId(id, "id");
        this.displayName = FloraIds.validateDisplayName(displayName);
    }

    public static PlantBuilder create(String namespace, String id, String displayName) {
        return new PlantBuilder(namespace, id, displayName);
    }

    public PlantBuilder style(PlantStyle style) {
        this.style = Objects.requireNonNull(style, "style");
        return this;
    }

    public PlantBuilder colors(int primaryRgb, int secondaryRgb) {
        this.primaryColor = FloraIds.validateRgb(primaryRgb, "primaryColor");
        this.secondaryColor = FloraIds.validateRgb(secondaryRgb, "secondaryColor");
        return this;
    }

    public PlantBuilder primaryColor(int rgb) {
        this.primaryColor = FloraIds.validateRgb(rgb, "primaryColor");
        return this;
    }

    public PlantBuilder secondaryColor(int rgb) {
        this.secondaryColor = FloraIds.validateRgb(rgb, "secondaryColor");
        return this;
    }

    public PlantBuilder effect(MaterialEffect effect) {
        this.effect = Objects.requireNonNull(effect, "effect");
        return this;
    }

    public PlantBuilder customTexture(TextureSource source) {
        this.customTexture = source;
        return this;
    }

    public PlantBuilder spawnInBiomes(BiomeSpawn biomeSpawn) {
        this.biomeSpawn = biomeSpawn;
        return this;
    }

    public PlantSpec build() {
        return new PlantSpec(namespace, id, displayName, style, primaryColor, secondaryColor, effect, customTexture, biomeSpawn);
    }
}
