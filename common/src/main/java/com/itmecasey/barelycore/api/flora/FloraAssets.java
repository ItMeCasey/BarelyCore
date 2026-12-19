package com.itmecasey.barelycore.api.flora;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.itmecasey.barelycore.api.material.MaterialAsset;
import com.itmecasey.barelycore.api.material.MaterialEffect;
import com.itmecasey.barelycore.api.material.MaterialForm;
import com.itmecasey.barelycore.api.material.MaterialItem;
import com.itmecasey.barelycore.api.material.MaterialSprites;
import com.itmecasey.barelycore.internal.material.FloraTemplates;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Generates client resource pack assets (textures, optional {@code .png.mcmeta}, block models, blockstates,
 * item models, 26.x item definitions, and {@code en_us.json}) for {@link TreeSpec}, {@link CropSpec},
 * {@link PlantSpec}, and {@link FlowerSpec}.
 */
public final class FloraAssets {
    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().setPrettyPrinting().create();

    private FloraAssets() { }

    /** Generates assets for a complete tree wood-set (log, stripped log, planks, leaves, sapling). */
    public static List<MaterialAsset> create(TreeSpec spec) {
        Objects.requireNonNull(spec, "spec");
        String ns = spec.namespace();
        List<MaterialAsset> out = new ArrayList<>();
        JsonObject lang = new JsonObject();

        // 1. Log (cube_column + axis blockstate)
        int heartwood = spec.hasHeartwoodColor() ? spec.heartwoodColor() : MaterialItem.NO_SECONDARY_COLOR;
        String logSideRef = emitBlockTexture(out, ns, spec.logId(), spec.customLogSide(), spec.logEffect(),
                () -> MaterialSprites.png(MaterialForm.LOG, spec.logColor(), heartwood, spec.logEffect(), spec.woodVariant()));
        String logTopRef = emitBlockTexture(out, ns, spec.logId() + "_top", spec.customLogTop(), spec.logEffect(),
                () -> MaterialSprites.pngTop(MaterialForm.LOG, spec.logColor(), heartwood, spec.logEffect(), spec.woodVariant()));
        addColumnBlock(out, ns, spec.logId(), logSideRef, logTopRef);
        lang.addProperty("block." + ns + "." + spec.logId(), spec.displayName() + " Log");

        // 2. Stripped Log (cube_column + axis blockstate)
        int stripColor = spec.hasHeartwoodColor() ? spec.heartwoodColor() : spec.logColor();
        String sLogSideRef = emitBlockTexture(out, ns, spec.strippedLogId(), spec.customStrippedLogSide(), spec.logEffect(),
                () -> MaterialSprites.png(MaterialForm.STRIPPED_LOG, stripColor, MaterialItem.NO_SECONDARY_COLOR, spec.logEffect(), spec.woodVariant()));
        String sLogTopRef = emitBlockTexture(out, ns, spec.strippedLogId() + "_top", spec.customStrippedLogTop(), spec.logEffect(),
                () -> MaterialSprites.pngTop(MaterialForm.STRIPPED_LOG, stripColor, MaterialItem.NO_SECONDARY_COLOR, spec.logEffect(), spec.woodVariant()));
        addColumnBlock(out, ns, spec.strippedLogId(), sLogSideRef, sLogTopRef);
        lang.addProperty("block." + ns + "." + spec.strippedLogId(), "Stripped " + spec.displayName() + " Log");

        // 3. Planks
        String planksRef = emitBlockTexture(out, ns, spec.planksId(), spec.customPlanks(), MaterialEffect.NONE,
                () -> MaterialSprites.png(MaterialForm.PLANKS, stripColor, MaterialItem.NO_SECONDARY_COLOR, MaterialEffect.NONE, spec.woodVariant()));
        addCubeBlock(out, ns, spec.planksId(), planksRef);
        lang.addProperty("block." + ns + "." + spec.planksId(), spec.displayName() + " Planks");

        // 4. Leaves
        String leavesRef = emitBlockTexture(out, ns, spec.leavesId(), spec.customLeaves(), spec.leafEffect(),
                () -> MaterialSprites.png(MaterialForm.LEAVES, spec.leafColor(), MaterialItem.NO_SECONDARY_COLOR, spec.leafEffect(), spec.leafVariant()));
        addCubeBlock(out, ns, spec.leavesId(), leavesRef);
        lang.addProperty("block." + ns + "." + spec.leavesId(), spec.displayName() + " Leaves");

        // 5. Sapling (two-tone cross block + flat item model)
        String sapRef = emitBlockTexture(out, ns, spec.saplingId(), spec.customSapling(), spec.saplingEffect(),
                () -> MaterialSprites.png(MaterialForm.SAPLING, spec.leafColor(), spec.logColor(), spec.saplingEffect(), spec.saplingVariant()));
        addCrossLikeBlock(out, ns, spec.saplingId(), sapRef, PlantModel.CROSS);
        lang.addProperty("block." + ns + "." + spec.saplingId(), spec.displayName() + " Sapling");

        out.add(asset("assets/" + ns + "/lang/en_us.json", GSON.toJson(lang)));
        return List.copyOf(out);
    }

    /** Generates assets for a crop block (all growth stages, {@code age=0..maxAge} blockstate) and its seed item. */
    public static List<MaterialAsset> create(CropSpec spec) {
        Objects.requireNonNull(spec, "spec");
        String ns = spec.namespace();
        List<MaterialAsset> out = new ArrayList<>();
        JsonObject lang = new JsonObject();

        // Stage textures and models
        for (int s = 0; s < spec.stages(); s++) {
            final int stage = s;
            int templateStage = spec.stages() == 1 ? 3 : Math.min(3, (int) Math.round(stage * 3.0 / (spec.stages() - 1)));
            MaterialEffect eff = spec.stageEffects().getOrDefault(stage, MaterialEffect.NONE);
            String stageId = spec.id() + "_stage" + stage;
            String texRef = emitBlockTexture(out, ns, stageId, spec.stageTextures().get(stage), eff,
                    () -> FloraTemplates.encode(
                            FloraTemplates.cropStage(spec.style().templateName(), templateStage, spec.foliageColor(), spec.cropColor()),
                            spec.cropColor(), eff));
            PlantModel m = spec.modelType();
            out.add(asset("assets/" + ns + "/models/block/" + stageId + ".json",
                    "{\"parent\":\"" + m.parentModel() + "\",\"textures\":{\"" + m.textureKey() + "\":\"" + texRef + "\"}}"));
        }

        // Age-mapped blockstate
        JsonObject variants = new JsonObject();
        for (int age = 0; age <= spec.maxAge(); age++) {
            int stage = spec.visualStageForAge(age);
            JsonObject modelObj = new JsonObject();
            modelObj.addProperty("model", ns + ":block/" + spec.id() + "_stage" + stage);
            variants.add("age=" + age, modelObj);
        }
        JsonObject blockstate = new JsonObject();
        blockstate.add("variants", variants);
        out.add(asset("assets/" + ns + "/blockstates/" + spec.id() + ".json", GSON.toJson(blockstate)));

        // Custom seed item
        String seedRef = emitItemTexture(out, ns, spec.seedId(), spec.customSeed(), spec.seedEffect(),
                () -> MaterialSprites.png(MaterialForm.SEED, spec.seedColor(), spec.seedSecondaryColor(), spec.seedEffect(), spec.seedVariant()));
        out.add(asset("assets/" + ns + "/models/item/" + spec.seedId() + ".json",
                "{\"parent\":\"minecraft:item/generated\",\"textures\":{\"layer0\":\"" + seedRef + "\"}}"));
        out.add(asset("assets/" + ns + "/items/" + spec.seedId() + ".json",
                "{\"model\":{\"type\":\"minecraft:model\",\"model\":\"" + ns + ":item/" + spec.seedId() + "\"}}"));

        lang.addProperty("block." + ns + "." + spec.id(), spec.displayName());
        lang.addProperty("item." + ns + "." + spec.seedId(), spec.seedDisplayName());
        out.add(asset("assets/" + ns + "/lang/en_us.json", GSON.toJson(lang)));
        return List.copyOf(out);
    }

    /** Generates assets for a plant block (tuft, fern, mushroom, reed). */
    public static List<MaterialAsset> create(PlantSpec spec) {
        Objects.requireNonNull(spec, "spec");
        String ns = spec.namespace();
        List<MaterialAsset> out = new ArrayList<>();
        String texRef = emitBlockTexture(out, ns, spec.id(), spec.customTexture(), spec.effect(),
                () -> FloraTemplates.encode(
                        FloraTemplates.plant(spec.style().templateName(), spec.primaryColor(), spec.secondaryColor()),
                        spec.secondaryColor(), spec.effect()));
        addCrossLikeBlock(out, ns, spec.id(), texRef, PlantModel.CROSS);
        JsonObject lang = new JsonObject();
        lang.addProperty("block." + ns + "." + spec.id(), spec.displayName());
        out.add(asset("assets/" + ns + "/lang/en_us.json", GSON.toJson(lang)));
        return List.copyOf(out);
    }

    /** Generates assets for a 3-color flower block (plus optional potted flower variant). */
    public static List<MaterialAsset> create(FlowerSpec spec) {
        Objects.requireNonNull(spec, "spec");
        String ns = spec.namespace();
        List<MaterialAsset> out = new ArrayList<>();
        int accent = spec.hasAccentColor() ? spec.accentColor() : FloraTemplates.deriveFlowerAccent(spec.petalColor());
        String texRef = emitBlockTexture(out, ns, spec.id(), spec.customTexture(), spec.effect(),
                () -> FloraTemplates.encode(
                        FloraTemplates.flower(spec.style().templateName(), spec.stemColor(), spec.petalColor(), accent),
                        spec.petalColor(), spec.effect()));
        addCrossLikeBlock(out, ns, spec.id(), texRef, PlantModel.CROSS);
        JsonObject lang = new JsonObject();
        lang.addProperty("block." + ns + "." + spec.id(), spec.displayName());
        if (spec.potted()) {
            String potId = "potted_" + spec.id();
            out.add(asset("assets/" + ns + "/models/block/" + potId + ".json",
                    "{\"parent\":\"minecraft:block/flower_pot_cross\",\"textures\":{\"plant\":\"" + texRef + "\"}}"));
            out.add(asset("assets/" + ns + "/blockstates/" + potId + ".json",
                    "{\"variants\":{\"\":{\"model\":\"" + ns + ":block/" + potId + "\"}}}"));
            lang.addProperty("block." + ns + "." + potId, "Potted " + spec.displayName());
        }
        out.add(asset("assets/" + ns + "/lang/en_us.json", GSON.toJson(lang)));
        return List.copyOf(out);
    }

    /** Installs generated flora assets beneath {@code resourcesRoot}, merging locale and tag files cleanly. */
    public static void install(Path resourcesRoot, List<MaterialAsset> assets, boolean replaceExisting) throws IOException {
        Objects.requireNonNull(resourcesRoot, "resourcesRoot");
        Objects.requireNonNull(assets, "assets");
        Path root = resourcesRoot.toAbsolutePath().normalize();
        List<Path> targets = new ArrayList<>(assets.size());
        List<byte[]> contents = new ArrayList<>(assets.size());
        Map<Path, byte[]> previous = new LinkedHashMap<>();
        for (MaterialAsset asset : assets) {
            Path target = root.resolve(asset.path()).normalize();
            if (!target.startsWith(root)) throw new IllegalArgumentException("Asset path escapes resources root: " + asset.path());
            byte[] bytes = asset.contents();
            if (Files.exists(target)) {
                boolean language = asset.path().startsWith("assets/") && asset.path().endsWith("/lang/en_us.json");
                boolean tag = asset.path().startsWith("data/") && asset.path().contains("/tags/");
                if (!Files.isRegularFile(target) || (!language && !tag && !replaceExisting)) {
                    throw new IOException("Refusing to overwrite existing asset: " + target);
                }
                byte[] original = Files.readAllBytes(target);
                previous.put(target, original);
                if (language) bytes = mergeLanguage(original, bytes, target, replaceExisting);
                if (tag) bytes = mergeTag(original, bytes, target);
            }
            targets.add(target);
            contents.add(bytes);
        }
        List<Path> written = new ArrayList<>(targets.size());
        try {
            for (int i = 0; i < assets.size(); i++) {
                Path target = targets.get(i);
                Files.createDirectories(target.getParent());
                if (previous.containsKey(target)) {
                    Files.write(target, contents.get(i), StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE);
                } else {
                    Files.write(target, contents.get(i), StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
                }
                written.add(target);
            }
        } catch (IOException | RuntimeException exception) {
            for (Map.Entry<Path, byte[]> restored : previous.entrySet()) {
                try {
                    Files.write(restored.getKey(), restored.getValue(), StandardOpenOption.CREATE,
                            StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE);
                } catch (IOException rollbackFailure) {
                    exception.addSuppressed(rollbackFailure);
                }
            }
            for (Path target : written) {
                if (previous.containsKey(target)) continue;
                try {
                    Files.deleteIfExists(target);
                } catch (IOException rollbackFailure) {
                    exception.addSuppressed(rollbackFailure);
                }
            }
            throw exception;
        }
    }

    private static String emitBlockTexture(List<MaterialAsset> out, String ns, String id,
            TextureSource override, MaterialEffect effect, java.util.function.Supplier<byte[]> defaultBytes) {
        if (override != null && override.isExisting()) return override.existingTextureId();
        String texPath = "assets/" + ns + "/textures/block/" + id + ".png";
        byte[] bytes = override != null ? override.readBytes() : defaultBytes.get();
        out.add(new MaterialAsset(texPath, bytes));
        if (override == null) {
            String mcmeta = MaterialSprites.mcmeta(effect);
            if (mcmeta != null) out.add(asset(texPath + ".mcmeta", mcmeta));
        }
        return ns + ":block/" + id;
    }

    private static String emitItemTexture(List<MaterialAsset> out, String ns, String id,
            TextureSource override, MaterialEffect effect, java.util.function.Supplier<byte[]> defaultBytes) {
        if (override != null && override.isExisting()) return override.existingTextureId();
        String texPath = "assets/" + ns + "/textures/item/" + id + ".png";
        byte[] bytes = override != null ? override.readBytes() : defaultBytes.get();
        out.add(new MaterialAsset(texPath, bytes));
        if (override == null) {
            String mcmeta = MaterialSprites.mcmeta(effect);
            if (mcmeta != null) out.add(asset(texPath + ".mcmeta", mcmeta));
        }
        return ns + ":item/" + id;
    }

    private static void addColumnBlock(List<MaterialAsset> out, String ns, String id, String sideRef, String topRef) {
        String model = ns + ":block/" + id;
        out.add(asset("assets/" + ns + "/models/block/" + id + ".json",
                "{\"parent\":\"minecraft:block/cube_column\",\"textures\":{\"end\":\"" + topRef + "\",\"side\":\"" + sideRef + "\"}}"));
        out.add(asset("assets/" + ns + "/blockstates/" + id + ".json",
                "{\"variants\":{\"axis=x\":{\"model\":\"" + model + "\",\"x\":90,\"y\":90},"
                        + "\"axis=y\":{\"model\":\"" + model + "\"},"
                        + "\"axis=z\":{\"model\":\"" + model + "\",\"x\":90}}}"));
        out.add(asset("assets/" + ns + "/items/" + id + ".json",
                "{\"model\":{\"type\":\"minecraft:model\",\"model\":\"" + model + "\"}}"));
    }

    private static void addCubeBlock(List<MaterialAsset> out, String ns, String id, String texRef) {
        String model = ns + ":block/" + id;
        out.add(asset("assets/" + ns + "/models/block/" + id + ".json",
                "{\"parent\":\"minecraft:block/cube_all\",\"textures\":{\"all\":\"" + texRef + "\"}}"));
        out.add(asset("assets/" + ns + "/blockstates/" + id + ".json",
                "{\"variants\":{\"\":{\"model\":\"" + model + "\"}}}"));
        out.add(asset("assets/" + ns + "/items/" + id + ".json",
                "{\"model\":{\"type\":\"minecraft:model\",\"model\":\"" + model + "\"}}"));
    }

    private static void addCrossLikeBlock(List<MaterialAsset> out, String ns, String id, String texRef, PlantModel modelType) {
        String blockModel = ns + ":block/" + id;
        String itemModel = ns + ":item/" + id;
        out.add(asset("assets/" + ns + "/models/block/" + id + ".json",
                "{\"parent\":\"" + modelType.parentModel() + "\",\"textures\":{\"" + modelType.textureKey() + "\":\"" + texRef + "\"}}"));
        out.add(asset("assets/" + ns + "/blockstates/" + id + ".json",
                "{\"variants\":{\"\":{\"model\":\"" + blockModel + "\"}}}"));
        out.add(asset("assets/" + ns + "/models/item/" + id + ".json",
                "{\"parent\":\"minecraft:item/generated\",\"textures\":{\"layer0\":\"" + texRef + "\"}}"));
        out.add(asset("assets/" + ns + "/items/" + id + ".json",
                "{\"model\":{\"type\":\"minecraft:model\",\"model\":\"" + itemModel + "\"}}"));
    }

    private static byte[] mergeTag(byte[] existing, byte[] generated, Path target) throws IOException {
        try {
            JsonObject merged = JsonParser.parseString(new String(existing, StandardCharsets.UTF_8)).getAsJsonObject();
            var values = merged.getAsJsonArray("values");
            if (values == null) throw new IOException("Tag file has no values list: " + target);
            for (JsonElement value : JsonParser.parseString(new String(generated, StandardCharsets.UTF_8))
                    .getAsJsonObject().getAsJsonArray("values")) {
                if (!values.contains(value)) values.add(value);
            }
            return GSON.toJson(merged).getBytes(StandardCharsets.UTF_8);
        } catch (JsonParseException | IllegalStateException | ClassCastException exception) {
            throw new IOException("Could not parse tag file " + target, exception);
        }
    }

    private static byte[] mergeLanguage(byte[] existing, byte[] generated, Path target, boolean replace) throws IOException {
        try {
            JsonElement parsed = JsonParser.parseString(new String(existing, StandardCharsets.UTF_8));
            if (!parsed.isJsonObject()) throw new IOException("Locale file must contain a JSON object: " + target);
            JsonObject merged = parsed.getAsJsonObject();
            JsonObject additions = JsonParser.parseString(new String(generated, StandardCharsets.UTF_8)).getAsJsonObject();
            for (Map.Entry<String, JsonElement> entry : additions.entrySet()) {
                JsonElement oldValue = merged.get(entry.getKey());
                if (!replace && oldValue != null && !oldValue.equals(entry.getValue())) {
                    throw new IOException("Conflicting translation key " + entry.getKey() + " in " + target);
                }
                merged.add(entry.getKey(), entry.getValue());
            }
            return GSON.toJson(merged).getBytes(StandardCharsets.UTF_8);
        } catch (JsonParseException | IllegalStateException exception) {
            throw new IOException("Could not parse locale file " + target, exception);
        }
    }

    private static MaterialAsset asset(String path, String contents) {
        return new MaterialAsset(path, contents.getBytes(StandardCharsets.UTF_8));
    }
}
