package com.itmecasey.barelycore.api.material;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Builds the texture and client definition files for a caller-registered material item. */
public final class MaterialAssets {
    private static final Gson LANGUAGE_GSON = new GsonBuilder().disableHtmlEscaping().setPrettyPrinting().create();

    private MaterialAssets() { }

    /** Creates model, item-definition, locale, and PNG assets for the Minecraft 26.3 resource format. */
    public static List<MaterialAsset> create(MaterialItem item) {
        if (item == null) throw new NullPointerException("item");
        return createAll(List.of(item));
    }

    private static List<MaterialAsset> createItemAssets(MaterialItem item) {
        if (item.form().isBlock()) return createBlockAssets(item);
        String texture = item.namespace() + ":item/" + item.id();
        String texturePath = "assets/" + item.namespace() + "/textures/item/" + item.id() + ".png";
        String model = "{\"parent\":\"minecraft:item/generated\",\"textures\":{\"layer0\":\"" + texture + "\"}}";
        String definition = "{\"model\":{\"type\":\"minecraft:model\",\"model\":\"" + item.namespace() + ":item/" + item.id() + "\"}}";
        List<MaterialAsset> result = new ArrayList<>(4);
        result.add(asset(texturePath, MaterialSprites.png(item.form(), item.color(), item.secondaryColor(), item.effect(), item.variant())));
        String mcmeta = MaterialSprites.mcmeta(item.effect());
        if (mcmeta != null) result.add(asset(texturePath + ".mcmeta", mcmeta));
        result.add(asset("assets/" + item.namespace() + "/models/item/" + item.id() + ".json", model));
        result.add(asset("assets/" + item.namespace() + "/items/" + item.id() + ".json", definition));
        return result;
    }

    /** A block form: block texture(s), cube, column, or cross model, one blockstate variant, and the item definition of its block item. */
    private static List<MaterialAsset> createBlockAssets(MaterialItem item) {
        String model = item.namespace() + ":block/" + item.id();
        String texturePath = "assets/" + item.namespace() + "/textures/block/" + item.id() + ".png";
        boolean cross = item.form().isCrossBlock();
        boolean column = item.form().isColumnBlock();
        String blockModel;
        if (cross) {
            blockModel = "{\"parent\":\"minecraft:block/cross\",\"textures\":{\"cross\":\"" + model + "\"}}";
        } else if (column) {
            blockModel = "{\"parent\":\"minecraft:block/cube_column\",\"textures\":{\"end\":\"" + model + "_top\",\"side\":\"" + model + "\"}}";
        } else {
            blockModel = "{\"parent\":\"minecraft:block/cube_all\",\"textures\":{\"all\":\"" + model + "\"}}";
        }
        List<MaterialAsset> result = new ArrayList<>(column ? 7 : 6);
        result.add(asset(texturePath, MaterialSprites.png(item.form(), item.color(), item.secondaryColor(), item.effect(), item.variant())));
        String mcmeta = MaterialSprites.mcmeta(item.effect());
        if (mcmeta != null) result.add(asset(texturePath + ".mcmeta", mcmeta));
        if (column) {
            String topPath = "assets/" + item.namespace() + "/textures/block/" + item.id() + "_top.png";
            result.add(asset(topPath, MaterialSprites.pngTop(item.form(), item.color(), item.secondaryColor(), item.effect(), item.variant())));
            if (mcmeta != null) result.add(asset(topPath + ".mcmeta", mcmeta));
        }
        result.add(asset("assets/" + item.namespace() + "/models/block/" + item.id() + ".json", blockModel));
        result.add(asset("assets/" + item.namespace() + "/blockstates/" + item.id() + ".json",
            "{\"variants\":{\"\":{\"model\":\"" + model + "\"}}}"));
        if (cross) {
            String itemModel = item.namespace() + ":item/" + item.id();
            result.add(asset("assets/" + item.namespace() + "/models/item/" + item.id() + ".json",
                "{\"parent\":\"minecraft:item/generated\",\"textures\":{\"layer0\":\"" + model + "\"}}"));
            result.add(asset("assets/" + item.namespace() + "/items/" + item.id() + ".json",
                "{\"model\":{\"type\":\"minecraft:model\",\"model\":\"" + itemModel + "\"}}"));
        } else {
            result.add(asset("assets/" + item.namespace() + "/items/" + item.id() + ".json",
                "{\"model\":{\"type\":\"minecraft:model\",\"model\":\"" + model + "\"}}"));
        }
        return result;
    }

    /** The translation key of an item form, or of the block behind a block form. */
    public static String translationKey(MaterialItem item) {
        Objects.requireNonNull(item, "item");
        return (item.form().isBlock() ? "block." : "item.") + item.namespace() + "." + item.id();
    }

    /** Creates assets for several items, grouping translations into the normal locale file per namespace. */
    public static List<MaterialAsset> createAll(Iterable<MaterialItem> items) {
        Objects.requireNonNull(items, "items");
        List<MaterialAsset> assets = new ArrayList<>();
        Set<String> paths = new HashSet<>();
        Set<String> itemIds = new HashSet<>();
        Map<String, JsonObject> languageFiles = new LinkedHashMap<>();
        for (MaterialItem item : items) {
            Objects.requireNonNull(item, "item");
            String itemId = item.namespace() + ":" + item.id();
            if (!itemIds.add(itemId)) throw new IllegalArgumentException("Duplicate material item ID: " + itemId);
            for (MaterialAsset asset : createItemAssets(item)) {
                if (!paths.add(asset.path())) throw new IllegalArgumentException("Duplicate generated asset path: " + asset.path());
                assets.add(asset);
            }
            languageFiles.computeIfAbsent(item.namespace(), ignored -> new JsonObject())
                    .addProperty(translationKey(item), item.displayName());
        }
        for (Map.Entry<String, JsonObject> language : languageFiles.entrySet()) {
            MaterialAsset asset = asset("assets/" + language.getKey() + "/lang/en_us.json", LANGUAGE_GSON.toJson(language.getValue()));
            if (!paths.add(asset.path())) throw new IllegalArgumentException("Duplicate generated asset path: " + asset.path());
            assets.add(asset);
        }
        return List.copyOf(assets);
    }

    /** Writes generated assets beneath {@code resourcesRoot}, refusing to replace any existing file. */
    public static void install(Path resourcesRoot, Iterable<MaterialItem> items) throws IOException {
        install(resourcesRoot, items, false);
    }

    /**
     * Writes generated assets beneath {@code resourcesRoot}. With {@code replaceExisting} a second run regenerates the
     * same files and updates their names in the locale file; without it an existing file or a different name is an error.
     * Other keys of an existing locale file are kept either way, and a failed run restores what it changed.
     */
    public static void install(Path resourcesRoot, Iterable<MaterialItem> items, boolean replaceExisting) throws IOException {
        Objects.requireNonNull(resourcesRoot, "resourcesRoot");
        write(resourcesRoot, createAll(items), replaceExisting);
    }

    /** Writes files for this class and {@link MaterialData}; locale and tag files are merged, never replaced. */
    static void write(Path resourcesRoot, List<MaterialAsset> assets, boolean replaceExisting) throws IOException {
        Path root = resourcesRoot.toAbsolutePath().normalize();
        List<Path> targets = new ArrayList<>(assets.size());
        List<byte[]> contents = new ArrayList<>(assets.size());
        Map<Path, byte[]> previous = new LinkedHashMap<>();
        for (MaterialAsset asset : assets) {
            Path target = root.resolve(asset.path()).normalize();
            if (!target.startsWith(root)) throw new IllegalArgumentException("Asset path escapes resources root: " + asset.path());
            byte[] bytes = asset.contents();
            if (Files.exists(target)) {
                boolean language = isLanguageFile(asset.path());
                boolean tag = isTagFile(asset.path());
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

    private static boolean isLanguageFile(String path) {
        return path.startsWith("assets/") && path.endsWith("/lang/en_us.json");
    }

    private static boolean isTagFile(String path) {
        return path.startsWith("data/") && path.contains("/tags/");
    }

    /** Adds the generated entries to a tag file, keeping what is there. */
    private static byte[] mergeTag(byte[] existing, byte[] generated, Path target) throws IOException {
        try {
            JsonObject merged = JsonParser.parseString(new String(existing, StandardCharsets.UTF_8)).getAsJsonObject();
            var values = merged.getAsJsonArray("values");
            if (values == null) throw new IOException("Tag file has no values list: " + target);
            for (JsonElement value : JsonParser.parseString(new String(generated, StandardCharsets.UTF_8))
                    .getAsJsonObject().getAsJsonArray("values")) {
                if (!values.contains(value)) values.add(value);
            }
            return LANGUAGE_GSON.toJson(merged).getBytes(StandardCharsets.UTF_8);
        } catch (JsonParseException | IllegalStateException | ClassCastException exception) {
            throw new IOException("Could not parse tag file " + target, exception);
        }
    }

    private static byte[] mergeLanguage(byte[] existing, byte[] generated, Path target, boolean replace) throws IOException {
        JsonObject merged;
        try {
            JsonElement parsed = JsonParser.parseString(new String(existing, StandardCharsets.UTF_8));
            if (!parsed.isJsonObject()) throw new IOException("Locale file must contain a JSON object: " + target);
            merged = parsed.getAsJsonObject();
            JsonObject additions = JsonParser.parseString(new String(generated, StandardCharsets.UTF_8)).getAsJsonObject();
            for (Map.Entry<String, JsonElement> entry : additions.entrySet()) {
                JsonElement oldValue = merged.get(entry.getKey());
                if (!replace && oldValue != null && !oldValue.equals(entry.getValue())) {
                    throw new IOException("Conflicting translation key " + entry.getKey() + " in " + target);
                }
                merged.add(entry.getKey(), entry.getValue());
            }
        } catch (JsonParseException | IllegalStateException exception) {
            throw new IOException("Could not parse locale file " + target, exception);
        }
        return LANGUAGE_GSON.toJson(merged).getBytes(StandardCharsets.UTF_8);
    }

    private static MaterialAsset asset(String path, String contents) {
        return new MaterialAsset(path, contents.getBytes(StandardCharsets.UTF_8));
    }

    private static MaterialAsset asset(String path, byte[] contents) {
        return new MaterialAsset(path, contents);
    }

}
