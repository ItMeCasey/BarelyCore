package com.itmecasey.barelycore.api.flora;

import java.util.Locale;

/** Default 32x32 3-color flower template styles bundled in Barely Core. */
public enum FlowerStyle {
    BLOSSOM,
    TULIP,
    STAR,
    CLUSTER;

    public String templateName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
