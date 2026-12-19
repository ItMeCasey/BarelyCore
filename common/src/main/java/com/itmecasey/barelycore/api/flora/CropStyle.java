package com.itmecasey.barelycore.api.flora;

import java.util.Locale;

/** Default 32x32 4-stage crop template families bundled in Barely Core. */
public enum CropStyle {
    GRAIN(PlantModel.CROP),
    BUSH(PlantModel.CROSS),
    ROOT(PlantModel.CROP),
    VINE(PlantModel.CROSS);

    private final PlantModel defaultModel;

    CropStyle(PlantModel defaultModel) {
        this.defaultModel = defaultModel;
    }

    public String templateName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public PlantModel defaultModel() {
        return defaultModel;
    }
}
