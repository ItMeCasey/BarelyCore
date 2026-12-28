package com.itmecasey.barelycore.api.viewer;

import java.util.List;
import java.util.Objects;

/**
 * A viewer-agnostic info page attached to one or more resource ids ({@code namespace:path}).
 *
 * @param targetIds       item or fluid ids this info page applies to
 * @param descriptionKeys translation keys rendered as info paragraphs
 */
public record ViewerInfo(List<String> targetIds, List<String> descriptionKeys) {
    public ViewerInfo {
        Objects.requireNonNull(targetIds, "targetIds");
        Objects.requireNonNull(descriptionKeys, "descriptionKeys");
        targetIds = List.copyOf(targetIds);
        descriptionKeys = List.copyOf(descriptionKeys);
        if (targetIds.isEmpty()) {
            throw new IllegalArgumentException("targetIds must not be empty");
        }
        if (descriptionKeys.isEmpty()) {
            throw new IllegalArgumentException("descriptionKeys must not be empty");
        }
    }
}
