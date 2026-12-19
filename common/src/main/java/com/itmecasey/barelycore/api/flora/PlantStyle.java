package com.itmecasey.barelycore.api.flora;

import java.util.Locale;

/** Default 32x32 plant template styles bundled in Barely Core. */
public enum PlantStyle {
    TUFT,
    FERN,
    MUSHROOM,
    REED;

    public String templateName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
