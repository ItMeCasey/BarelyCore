package com.itmecasey.barelycore.api.flora;

import com.itmecasey.barelycore.api.material.MaterialEffect;
import com.itmecasey.barelycore.api.material.MaterialItem;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/** Fluent builder for {@link CropSpec} (custom seeds, default 4-stage crops, or custom textures per stage). */
public final class CropBuilder {
    private final String namespace;
    private final String id;
    private final String displayName;
    private CropStyle style = CropStyle.GRAIN;
    private int foliageColor = 0x45A848;
    private int cropColor = 0xE8B838;
    private int stages = 4;
    private int maxAge = -1;
    private PlantModel modelType;
    private String seedId;
    private String seedDisplayName;
    private int seedVariant;
    private int seedColor = -1;
    private int seedSecondaryColor = MaterialItem.NO_SECONDARY_COLOR;
    private MaterialEffect seedEffect = MaterialEffect.NONE;
    private TextureSource customSeed;
    private String dropItem;
    private int dropMin = 1;
    private int dropMax = 2;
    private final Map<Integer, TextureSource> stageTextures = new LinkedHashMap<>();
    private final Map<Integer, MaterialEffect> stageEffects = new LinkedHashMap<>();
    private BiomeSpawn biomeSpawn;

    private CropBuilder(String namespace, String id, String displayName) {
        this.namespace = FloraIds.validateNamespace(namespace);
        this.id = FloraIds.validateId(id, "id");
        this.displayName = FloraIds.validateDisplayName(displayName);
        this.seedId = id + "_seeds";
        this.seedDisplayName = displayName + " Seeds";
        this.dropItem = namespace + ":" + id;
    }

    public static CropBuilder create(String namespace, String id, String displayName) {
        return new CropBuilder(namespace, id, displayName);
    }

    public CropBuilder style(CropStyle style) {
        this.style = Objects.requireNonNull(style, "style");
        return this;
    }

    public CropBuilder foliageColor(int rgb) {
        this.foliageColor = FloraIds.validateRgb(rgb, "foliageColor");
        return this;
    }

    public CropBuilder cropColor(int rgb) {
        this.cropColor = FloraIds.validateRgb(rgb, "cropColor");
        return this;
    }

    public CropBuilder stages(int stages) {
        if (stages < 1) throw new IllegalArgumentException("stages must be >= 1");
        this.stages = stages;
        return this;
    }

    public CropBuilder maxAge(int maxAge) {
        if (maxAge < 0) throw new IllegalArgumentException("maxAge must be >= 0");
        this.maxAge = maxAge;
        return this;
    }

    public CropBuilder modelType(PlantModel modelType) {
        this.modelType = Objects.requireNonNull(modelType, "modelType");
        return this;
    }

    public CropBuilder seedId(String seedId) {
        this.seedId = FloraIds.validateId(seedId, "seedId");
        return this;
    }

    public CropBuilder seedDisplayName(String seedDisplayName) {
        this.seedDisplayName = FloraIds.validateDisplayName(seedDisplayName);
        return this;
    }

    public CropBuilder seedVariant(int variant) {
        this.seedVariant = variant;
        return this;
    }

    public CropBuilder seedColor(int primaryRgb) {
        this.seedColor = FloraIds.validateRgb(primaryRgb, "seedColor");
        return this;
    }

    public CropBuilder seedColor(int primaryRgb, int secondaryRgb) {
        this.seedColor = FloraIds.validateRgb(primaryRgb, "seedColor");
        this.seedSecondaryColor = FloraIds.validateRgb(secondaryRgb, "seedSecondaryColor");
        return this;
    }

    public CropBuilder seedEffect(MaterialEffect effect) {
        this.seedEffect = Objects.requireNonNull(effect, "seedEffect");
        return this;
    }

    public CropBuilder customSeed(TextureSource seedTexture) {
        this.customSeed = seedTexture;
        return this;
    }

    public CropBuilder dropItem(String itemId) {
        Objects.requireNonNull(itemId, "dropItem");
        if (itemId.isBlank()) throw new IllegalArgumentException("dropItem must not be blank");
        this.dropItem = itemId;
        return this;
    }

    public CropBuilder dropCount(int min, int max) {
        if (min < 0 || max < min) {
            throw new IllegalArgumentException("Invalid drop count range: " + min + ".." + max);
        }
        this.dropMin = min;
        this.dropMax = max;
        return this;
    }

    public CropBuilder stageTexture(int stage, TextureSource source) {
        if (stage < 0) throw new IllegalArgumentException("stage must be >= 0");
        Objects.requireNonNull(source, "source");
        this.stageTextures.put(stage, source);
        return this;
    }

    public CropBuilder stageTextures(TextureSource... sources) {
        Objects.requireNonNull(sources, "sources");
        this.stageTextures.clear();
        for (int i = 0; i < sources.length; i++) {
            this.stageTextures.put(i, Objects.requireNonNull(sources[i], "stage texture " + i));
        }
        if (sources.length > 0) this.stages = sources.length;
        return this;
    }

    public CropBuilder stageEffect(int stage, MaterialEffect effect) {
        if (stage < 0) throw new IllegalArgumentException("stage must be >= 0");
        this.stageEffects.put(stage, Objects.requireNonNull(effect, "effect"));
        return this;
    }

    public CropBuilder spawnInBiomes(BiomeSpawn biomeSpawn) {
        this.biomeSpawn = biomeSpawn;
        return this;
    }

    public CropSpec build() {
        int effectiveMaxAge = maxAge >= 0 ? maxAge : stages - 1;
        PlantModel effectiveModel = modelType != null ? modelType : style.defaultModel();
        int effectiveSeedColor = seedColor >= 0 ? seedColor : cropColor;
        return new CropSpec(namespace, id, displayName, style, foliageColor, cropColor,
                stages, effectiveMaxAge, effectiveModel, seedId, seedDisplayName, seedVariant,
                effectiveSeedColor, seedSecondaryColor, seedEffect, customSeed,
                dropItem, dropMin, dropMax, stageTextures, stageEffects, biomeSpawn);
    }
}
