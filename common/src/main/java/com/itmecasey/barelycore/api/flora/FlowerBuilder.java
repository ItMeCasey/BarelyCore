package com.itmecasey.barelycore.api.flora;

import com.itmecasey.barelycore.api.material.MaterialEffect;
import com.itmecasey.barelycore.api.material.MaterialItem;
import java.util.Objects;

/** Fluent builder for {@link FlowerSpec} (3-color flowers: stem, petal, and optional petal accent center). */
public final class FlowerBuilder {
    private final String namespace;
    private final String id;
    private final String displayName;
    private FlowerStyle style = FlowerStyle.BLOSSOM;
    private int stemColor = 0x3F9442;
    private int petalColor = 0xE03E4E;
    private int accentColor = MaterialItem.NO_SECONDARY_COLOR;
    private boolean potted = true;
    private String dyeOutput;
    private MaterialEffect effect = MaterialEffect.NONE;
    private TextureSource customTexture;
    private BiomeSpawn biomeSpawn;

    private FlowerBuilder(String namespace, String id, String displayName) {
        this.namespace = FloraIds.validateNamespace(namespace);
        this.id = FloraIds.validateId(id, "id");
        this.displayName = FloraIds.validateDisplayName(displayName);
    }

    public static FlowerBuilder create(String namespace, String id, String displayName) {
        return new FlowerBuilder(namespace, id, displayName);
    }

    public FlowerBuilder style(FlowerStyle style) {
        this.style = Objects.requireNonNull(style, "style");
        return this;
    }

    public FlowerBuilder stemColor(int rgb) {
        this.stemColor = FloraIds.validateRgb(rgb, "stemColor");
        return this;
    }

    public FlowerBuilder petalColor(int rgb) {
        this.petalColor = FloraIds.validateRgb(rgb, "petalColor");
        return this;
    }

    public FlowerBuilder accentColor(int rgb) {
        this.accentColor = FloraIds.validateRgb(rgb, "accentColor");
        return this;
    }

    public FlowerBuilder colors(int stemRgb, int petalRgb, int accentRgb) {
        this.stemColor = FloraIds.validateRgb(stemRgb, "stemColor");
        this.petalColor = FloraIds.validateRgb(petalRgb, "petalColor");
        this.accentColor = FloraIds.validateRgb(accentRgb, "accentColor");
        return this;
    }

    public FlowerBuilder potted(boolean potted) {
        this.potted = potted;
        return this;
    }

    public FlowerBuilder dyeOutput(String itemId) {
        if (itemId != null && itemId.isBlank()) {
            throw new IllegalArgumentException("dyeOutput must not be blank");
        }
        this.dyeOutput = itemId;
        return this;
    }

    public FlowerBuilder effect(MaterialEffect effect) {
        this.effect = Objects.requireNonNull(effect, "effect");
        return this;
    }

    public FlowerBuilder customTexture(TextureSource source) {
        this.customTexture = source;
        return this;
    }

    public FlowerBuilder spawnInBiomes(BiomeSpawn biomeSpawn) {
        this.biomeSpawn = biomeSpawn;
        return this;
    }

    public FlowerSpec build() {
        return new FlowerSpec(namespace, id, displayName, style, stemColor, petalColor, accentColor,
                potted, dyeOutput, effect, customTexture, biomeSpawn);
    }
}
