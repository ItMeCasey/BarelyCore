package com.itmecasey.barelycore.api.flora;

/** Block model geometry used for crops, plants, and flowers. */
public enum PlantModel {
    CROSS("minecraft:block/cross", "cross"),
    CROP("minecraft:block/crop", "crop");

    private final String parentModel;
    private final String textureKey;

    PlantModel(String parentModel, String textureKey) {
        this.parentModel = parentModel;
        this.textureKey = textureKey;
    }

    public String parentModel() {
        return parentModel;
    }

    public String textureKey() {
        return textureKey;
    }
}
