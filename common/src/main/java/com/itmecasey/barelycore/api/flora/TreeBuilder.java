package com.itmecasey.barelycore.api.flora;

import com.itmecasey.barelycore.api.material.MaterialEffect;
import com.itmecasey.barelycore.api.material.MaterialItem;
import java.util.Objects;

/** Fluent builder for {@link TreeSpec} (custom saplings, bark/heartwood logs, stripped logs, planks, and leaves). */
public final class TreeBuilder {
    private final String namespace;
    private final String woodName;
    private final String displayName;
    private int logColor = 0x5E4026;
    private int heartwoodColor = MaterialItem.NO_SECONDARY_COLOR;
    private int leafColor = 0x3F9E42;
    private int woodVariant;
    private int saplingVariant;
    private int leafVariant;
    private String logId;
    private String strippedLogId;
    private String planksId;
    private String leavesId;
    private String saplingId;
    private MaterialEffect logEffect = MaterialEffect.NONE;
    private MaterialEffect leafEffect = MaterialEffect.NONE;
    private MaterialEffect saplingEffect = MaterialEffect.NONE;
    private TextureSource customLogSide;
    private TextureSource customLogTop;
    private TextureSource customStrippedLogSide;
    private TextureSource customStrippedLogTop;
    private TextureSource customPlanks;
    private TextureSource customLeaves;
    private TextureSource customSapling;
    private TreeCanopy canopy = TreeCanopy.OAK;
    private int baseHeight = 4;
    private int heightRand = 2;
    private BiomeSpawn biomeSpawn;

    private TreeBuilder(String namespace, String woodName, String displayName) {
        this.namespace = FloraIds.validateNamespace(namespace);
        this.woodName = FloraIds.validateId(woodName, "woodName");
        this.displayName = FloraIds.validateDisplayName(displayName);
        this.logId = woodName + "_log";
        this.strippedLogId = "stripped_" + woodName + "_log";
        this.planksId = woodName + "_planks";
        this.leavesId = woodName + "_leaves";
        this.saplingId = woodName + "_sapling";
    }

    public static TreeBuilder create(String namespace, String woodName, String displayName) {
        return new TreeBuilder(namespace, woodName, displayName);
    }

    public TreeBuilder logColor(int rgb) {
        this.logColor = FloraIds.validateRgb(rgb, "logColor");
        return this;
    }

    public TreeBuilder heartwoodColor(int rgb) {
        this.heartwoodColor = FloraIds.validateRgb(rgb, "heartwoodColor");
        return this;
    }

    public TreeBuilder leafColor(int rgb) {
        this.leafColor = FloraIds.validateRgb(rgb, "leafColor");
        return this;
    }

    public TreeBuilder woodVariant(int variant) {
        this.woodVariant = variant;
        return this;
    }

    public TreeBuilder saplingVariant(int variant) {
        this.saplingVariant = variant;
        return this;
    }

    public TreeBuilder leafVariant(int variant) {
        this.leafVariant = variant;
        return this;
    }

    public TreeBuilder logId(String id) {
        this.logId = FloraIds.validateId(id, "logId");
        return this;
    }

    public TreeBuilder strippedLogId(String id) {
        this.strippedLogId = FloraIds.validateId(id, "strippedLogId");
        return this;
    }

    public TreeBuilder planksId(String id) {
        this.planksId = FloraIds.validateId(id, "planksId");
        return this;
    }

    public TreeBuilder leavesId(String id) {
        this.leavesId = FloraIds.validateId(id, "leavesId");
        return this;
    }

    public TreeBuilder saplingId(String id) {
        this.saplingId = FloraIds.validateId(id, "saplingId");
        return this;
    }

    public TreeBuilder logEffect(MaterialEffect effect) {
        this.logEffect = Objects.requireNonNull(effect, "logEffect");
        return this;
    }

    public TreeBuilder leafEffect(MaterialEffect effect) {
        this.leafEffect = Objects.requireNonNull(effect, "leafEffect");
        return this;
    }

    public TreeBuilder saplingEffect(MaterialEffect effect) {
        this.saplingEffect = Objects.requireNonNull(effect, "saplingEffect");
        return this;
    }

    public TreeBuilder customLog(TextureSource side, TextureSource top) {
        this.customLogSide = side;
        this.customLogTop = top;
        return this;
    }

    public TreeBuilder customStrippedLog(TextureSource side, TextureSource top) {
        this.customStrippedLogSide = side;
        this.customStrippedLogTop = top;
        return this;
    }

    public TreeBuilder customPlanks(TextureSource planks) {
        this.customPlanks = planks;
        return this;
    }

    public TreeBuilder customLeaves(TextureSource leaves) {
        this.customLeaves = leaves;
        return this;
    }

    public TreeBuilder customSapling(TextureSource sapling) {
        this.customSapling = sapling;
        return this;
    }

    public TreeBuilder canopy(TreeCanopy canopy) {
        this.canopy = Objects.requireNonNull(canopy, "canopy");
        return this;
    }

    public TreeBuilder trunkHeight(int baseHeight, int heightRand) {
        if (baseHeight < 1) throw new IllegalArgumentException("baseHeight must be >= 1");
        if (heightRand < 0) throw new IllegalArgumentException("heightRand must be >= 0");
        this.baseHeight = baseHeight;
        this.heightRand = heightRand;
        return this;
    }

    public TreeBuilder spawnInBiomes(BiomeSpawn biomeSpawn) {
        this.biomeSpawn = biomeSpawn;
        return this;
    }

    public TreeSpec build() {
        return new TreeSpec(namespace, woodName, displayName, logColor, heartwoodColor, leafColor,
                woodVariant, saplingVariant, leafVariant, logId, strippedLogId, planksId, leavesId, saplingId,
                logEffect, leafEffect, saplingEffect, customLogSide, customLogTop,
                customStrippedLogSide, customStrippedLogTop, customPlanks, customLeaves, customSapling,
                canopy, baseHeight, heightRand, biomeSpawn);
    }
}
