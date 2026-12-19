package com.itmecasey.barelycore.api.flora;

import com.itmecasey.barelycore.api.material.MaterialEffect;
import com.itmecasey.barelycore.api.material.MaterialItem;
import java.util.Objects;

/** Immutable specification for a complete custom tree wood-set (log, stripped log, planks, leaves, sapling). */
public record TreeSpec(
        String namespace,
        String woodName,
        String displayName,
        int logColor,
        int heartwoodColor,
        int leafColor,
        int woodVariant,
        int saplingVariant,
        int leafVariant,
        String logId,
        String strippedLogId,
        String planksId,
        String leavesId,
        String saplingId,
        MaterialEffect logEffect,
        MaterialEffect leafEffect,
        MaterialEffect saplingEffect,
        TextureSource customLogSide,
        TextureSource customLogTop,
        TextureSource customStrippedLogSide,
        TextureSource customStrippedLogTop,
        TextureSource customPlanks,
        TextureSource customLeaves,
        TextureSource customSapling,
        TreeCanopy canopy,
        int baseHeight,
        int heightRand,
        BiomeSpawn biomeSpawn
) {
    public TreeSpec {
        Objects.requireNonNull(namespace, "namespace");
        Objects.requireNonNull(woodName, "woodName");
        Objects.requireNonNull(displayName, "displayName");
        Objects.requireNonNull(logId, "logId");
        Objects.requireNonNull(strippedLogId, "strippedLogId");
        Objects.requireNonNull(planksId, "planksId");
        Objects.requireNonNull(leavesId, "leavesId");
        Objects.requireNonNull(saplingId, "saplingId");
        Objects.requireNonNull(logEffect, "logEffect");
        Objects.requireNonNull(leafEffect, "leafEffect");
        Objects.requireNonNull(saplingEffect, "saplingEffect");
        FloraIds.validateNamespace(namespace);
        FloraIds.validateId(woodName, "woodName");
        FloraIds.validateDisplayName(displayName);
        FloraIds.validateId(logId, "logId");
        FloraIds.validateId(strippedLogId, "strippedLogId");
        FloraIds.validateId(planksId, "planksId");
        FloraIds.validateId(leavesId, "leavesId");
        FloraIds.validateId(saplingId, "saplingId");
        FloraIds.validateRgb(logColor, "logColor");
        if (heartwoodColor != MaterialItem.NO_SECONDARY_COLOR) {
            FloraIds.validateRgb(heartwoodColor, "heartwoodColor");
        }
        FloraIds.validateRgb(leafColor, "leafColor");
        Objects.requireNonNull(canopy, "canopy");
        if (baseHeight < 1) throw new IllegalArgumentException("baseHeight must be >= 1");
        if (heightRand < 0) throw new IllegalArgumentException("heightRand must be >= 0");
    }

    /** Feature ID generated for this tree (used by both worldgen and {@code SaplingBlock}'s {@code TreeGrower}). */
    public String featureId() {
        return woodName + "_tree";
    }

    /** Whether an explicit heartwood color was supplied instead of auto-deriving from {@link #logColor()}. */
    public boolean hasHeartwoodColor() {
        return heartwoodColor != MaterialItem.NO_SECONDARY_COLOR;
    }
}
