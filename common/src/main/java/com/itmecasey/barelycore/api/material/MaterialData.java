package com.itmecasey.barelycore.api.material;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Builds the data files that go with {@link MaterialAssets}, in the 26.x data pack format: a loot table so each block
 * form drops itself, mining tags, {@code c:} material tags, and the obvious recipes (ingots and nuggets or storage
 * blocks, and smelting raw, ore or dust into ingots). Forms relate to each other by the usual ids: {@code tin_ingot},
 * {@code tin_nugget}, {@code tin_block}, {@code tin_ore}, {@code raw_tin}, {@code tin_dust}. An item named differently
 * still gets its loot table and mining tag, but no material tag or recipe.
 */
public final class MaterialData {
    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().setPrettyPrinting().create();

    private MaterialData() {}

    public static List<MaterialAsset> createAll(Iterable<MaterialItem> items) {
        Objects.requireNonNull(items, "items");
        Map<String, Object> files = new LinkedHashMap<>();
        Map<String, Set<String>> tags = new LinkedHashMap<>();
        Map<String, Map<MaterialForm, String>> materials = new LinkedHashMap<>();
        Set<String> ids = new LinkedHashSet<>();
        for (MaterialItem item : items) {
            String id = item.namespace() + ":" + item.id();
            if (!ids.add(id)) throw new IllegalArgumentException("Duplicate material item ID: " + id);
            if (item.form().isBlock()) {
                files.put("data/" + item.namespace() + "/loot_table/blocks/" + item.id() + ".json", selfDrop(id));
                tags.computeIfAbsent("data/minecraft/tags/block/mineable/" + tool(item.form()) + ".json",
                        key -> new LinkedHashSet<>()).add(id);
            }
            String material = material(item);
            if (material == null) continue;
            materials.computeIfAbsent(item.namespace() + ":" + material, key -> new LinkedHashMap<>()).put(item.form(), id);
            String group = group(item.form());
            if (group == null) continue;
            tag(tags, "item", group, material, id);
            if (item.form().isBlock()) tag(tags, "block", group, material, id);
        }
        for (var entry : materials.entrySet()) {
            String namespace = entry.getKey().substring(0, entry.getKey().indexOf(':'));
            String material = entry.getKey().substring(namespace.length() + 1);
            recipes(files, "data/" + namespace + "/recipe/", material, entry.getValue());
        }
        tags.forEach((path, values) -> {
            var tag = new LinkedHashMap<String, Object>();
            tag.put("values", List.copyOf(values));
            files.put(path, tag);
        });
        List<MaterialAsset> assets = new ArrayList<>(files.size());
        files.forEach((path, value) -> assets.add(
                new MaterialAsset(path, GSON.toJson(value).getBytes(StandardCharsets.UTF_8))));
        return List.copyOf(assets);
    }

    /** Writes the files beneath {@code resourcesRoot}; existing tag files gain the entries they lack. */
    public static void install(Path resourcesRoot, Iterable<MaterialItem> items, boolean replaceExisting)
            throws IOException {
        Objects.requireNonNull(resourcesRoot, "resourcesRoot");
        MaterialAssets.write(resourcesRoot, createAll(items), replaceExisting);
    }

    private static String tool(MaterialForm form) {
        return switch (form) {
            case SAND, GRAVEL -> "shovel";
            case LOG, PLANKS -> "axe";
            default -> "pickaxe";
        };
    }

    private static String group(MaterialForm form) {
        return switch (form) {
            case INGOT -> "ingots";
            case NUGGET -> "nuggets";
            case RAW -> "raw_materials";
            case GEM -> "gems";
            case DUST -> "dusts";
            case PLATE -> "plates";
            case GEAR -> "gears";
            case ROD -> "rods";
            case WIRE -> "wires";
            case STORAGE_BLOCK -> "storage_blocks";
            case ORE -> "ores";
            default -> null;
        };
    }

    /** The material an id names for its form, or null when the id does not follow the convention. */
    private static String material(MaterialItem item) {
        String id = item.id();
        if (item.form() == MaterialForm.RAW) return id.startsWith("raw_") && id.length() > 4 ? id.substring(4) : null;
        String suffix = switch (item.form()) {
            case STORAGE_BLOCK -> "_block";
            case GEM -> "";
            default -> "_" + item.form().name().toLowerCase(java.util.Locale.ROOT);
        };
        if (suffix.isEmpty()) return id;
        return id.endsWith(suffix) && id.length() > suffix.length() ? id.substring(0, id.length() - suffix.length()) : null;
    }

    private static void tag(Map<String, Set<String>> tags, String kind, String group, String material, String id) {
        String base = "data/c/tags/" + kind + "/" + group;
        tags.computeIfAbsent(base + "/" + material + ".json", key -> new LinkedHashSet<>()).add(id);
        tags.computeIfAbsent(base + ".json", key -> new LinkedHashSet<>()).add("#c:" + group + "/" + material);
    }

    private static void recipes(Map<String, Object> files, String folder, String material,
            Map<MaterialForm, String> forms) {
        String ingot = forms.get(MaterialForm.INGOT);
        if (ingot == null) return;
        String block = forms.get(MaterialForm.STORAGE_BLOCK);
        if (block != null) {
            files.put(folder + material + "_block.json", packed(ingot, block));
            files.put(folder + material + "_ingot_from_block.json", unpacked(block, ingot));
        }
        String nugget = forms.get(MaterialForm.NUGGET);
        if (nugget != null) {
            files.put(folder + material + "_nugget.json", unpacked(ingot, nugget));
            files.put(folder + material + "_ingot_from_nuggets.json", packed(nugget, ingot));
        }
        for (MaterialForm source : List.of(MaterialForm.RAW, MaterialForm.ORE, MaterialForm.DUST)) {
            String input = forms.get(source);
            if (input == null) continue;
            String name = material + "_ingot_from_" + source.name().toLowerCase(java.util.Locale.ROOT);
            files.put(folder + name + "_smelting.json", cooking("minecraft:smelting", input, ingot, 200));
            files.put(folder + name + "_blasting.json", cooking("minecraft:blasting", input, ingot, 100));
        }
    }

    private static Map<String, Object> map(Object... pairs) {
        var map = new LinkedHashMap<String, Object>();
        for (int i = 0; i < pairs.length; i += 2) map.put((String) pairs[i], pairs[i + 1]);
        return map;
    }

    private static Map<String, Object> packed(String input, String result) {
        return map("type", "minecraft:crafting_shaped", "key", map("#", input),
                "pattern", List.of("###", "###", "###"), "result", map("id", result));
    }

    private static Map<String, Object> unpacked(String input, String result) {
        return map("type", "minecraft:crafting_shapeless", "ingredients", List.of(input),
                "result", map("count", 9, "id", result));
    }

    private static Map<String, Object> cooking(String type, String input, String result, int time) {
        return map("type", type, "ingredient", input, "experience", 0.7, "cookingtime", time, "result", map("id", result));
    }

    private static Map<String, Object> selfDrop(String id) {
        return map("type", "minecraft:block", "pools", List.of(map(
                "condition", map("type", "minecraft:survives_explosion"),
                "entries", List.of(map("type", "minecraft:item", "name", id)), "rolls", 1)));
    }
}
