package com.itmecasey.barelycore.fixture;

import com.itmecasey.barelycore.api.material.MaterialAssets;
import com.itmecasey.barelycore.api.material.MaterialData;
import com.itmecasey.barelycore.api.material.MaterialForm;
import com.itmecasey.barelycore.api.material.MaterialItem;
import java.nio.file.Files;
import java.nio.file.Path;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParser;

public final class GenerateAssets {
    static final MaterialItem ITEM = new MaterialItem("barelycore_fixture", "copper_fabric",
            "Copper Fabric", MaterialForm.FABRIC_ROLL, 0xBA784F);

    static final MaterialItem TIN_INGOT = new MaterialItem("barelycore_fixture", "tin_ingot",
            "Tin Ingot", MaterialForm.INGOT, 0xB8C4CC);
    static final MaterialItem TIN_BLOCK = new MaterialItem("barelycore_fixture", "tin_block",
            "Block of Tin", MaterialForm.STORAGE_BLOCK, 0xB8C4CC);

    private GenerateAssets() {}

    public static void main(String[] args) throws Exception {
        var output = Path.of(args[0]);
        var materials = java.util.List.of(ITEM, TIN_INGOT, TIN_BLOCK);
        var files = new java.util.ArrayList<>(MaterialAssets.createAll(materials));
        files.addAll(MaterialData.createAll(materials));
        for (var asset : files) {
            var file = output.resolve(asset.path());
            Files.createDirectories(file.getParent());
            Files.write(file, asset.contents());
        }
        var locale = output.resolve("assets/barelycore_fixture/lang/en_us.json");
        var names = JsonParser.parseString(Files.readString(locale)).getAsJsonObject();
        names.addProperty("item.barelycore_fixture.tinted_water_bucket", "Tinted Water Bucket");
        Files.writeString(locale, new GsonBuilder().setPrettyPrinting().create().toJson(names) + "\n");
    }
}
