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
                String mineTool = tool(item.form());
                if (mineTool != null) {
                    tags.computeIfAbsent("data/minecraft/tags/block/mineable/" + mineTool + ".json",
                            key -> new LinkedHashSet<>()).add(id);
                }
                addVanillaBlockTags(tags, item.form(), id);
                addOreInGroundTags(tags, item.form(), id);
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
            case LEAVES -> "hoe";
            case SAPLING -> null;
            case SAND, GRAVEL -> "shovel";
            case LOG, STRIPPED_LOG, PLANKS -> "axe";
            default -> "pickaxe";
        };
    }

    private static void addVanillaBlockTags(Map<String, Set<String>> tags, MaterialForm form, String id) {
        String name = switch (form) {
            case LEAVES -> "leaves";
            case SAPLING -> "saplings";
            case LOG, STRIPPED_LOG -> "logs";
            case PLANKS -> "planks";
            default -> null;
        };
        if (name == null) return;
        tags.computeIfAbsent("data/minecraft/tags/block/" + name + ".json", key -> new LinkedHashSet<>()).add(id);
        tags.computeIfAbsent("data/minecraft/tags/item/" + name + ".json", key -> new LinkedHashSet<>()).add(id);
    }

    private static void addOreInGroundTags(Map<String, Set<String>> tags, MaterialForm form, String id) {
        String ground = switch (form) {
            case DEEPSLATE_ORE -> "deepslate";
            case NETHER_ORE -> "netherrack";
            case END_ORE -> "end_stone";
            default -> null;
        };
        if (ground == null) return;
        tags.computeIfAbsent("data/c/tags/block/ores_in_ground/" + ground + ".json", key -> new LinkedHashSet<>()).add(id);
        tags.computeIfAbsent("data/c/tags/item/ores_in_ground/" + ground + ".json", key -> new LinkedHashSet<>()).add(id);
    }

    private static String group(MaterialForm form) {
        return switch (form) {
            case INGOT -> "ingots";
            case NUGGET -> "nuggets";
            case RAW -> "raw_materials";
            case GEM, CRYSTAL -> "gems";
            case DUST -> "dusts";
            case SMALL_DUST -> "small_dusts";
            case DIRTY_DUST -> "dirty_dusts";
            case PLATE -> "plates";
            case FOIL -> "foils";
            case GEAR -> "gears";
            case ROD -> "rods";
            case WIRE -> "wires";
            case RING -> "rings";
            case CRUSHED -> "crushed_raw_materials";
            case CLUMP -> "clumps";
            case SHARD, PRISM -> "shards";
            case COIN -> "coins";
            case FIBERS -> "fibers";
            case SEED -> "seeds";
            case STORAGE_BLOCK, RAW_BLOCK, CRYSTAL_BLOCK -> "storage_blocks";
            case ORE, DEEPSLATE_ORE, NETHER_ORE, END_ORE -> "ores";
            default -> null;
        };
    }

    /** The material an id names for its form, or null when the id does not follow the convention. */
    private static String material(MaterialItem item) {
        String id = item.id();
        return switch (item.form()) {
            case RAW -> id.startsWith("raw_") && id.length() > 4 ? id.substring(4) : null;
            case CRUSHED -> id.startsWith("crushed_") && id.length() > 8
                    ? id.substring(8)
                    : stripSuffix(id, "_crushed");
            case SMALL_DUST -> {
                String stripped = stripSuffix(id, "_small_dust");
                if (stripped != null) yield stripped;
                yield id.startsWith("small_") && id.endsWith("_dust") && id.length() > 11
                        ? id.substring(6, id.length() - 5) : null;
            }
            case DIRTY_DUST -> {
                String stripped = stripSuffix(id, "_dirty_dust");
                if (stripped != null) yield stripped;
                yield id.startsWith("dirty_") && id.endsWith("_dust") && id.length() > 11
                        ? id.substring(6, id.length() - 5) : null;
            }
            case GEM, CRYSTAL -> {
                String stripped = stripSuffix(id, "_gem", "_crystal");
                yield stripped != null ? stripped : id;
            }
            case PRISM -> {
                String stripped = stripSuffix(id, "_prism", "_shard");
                yield stripped != null ? stripped : id;
            }
            case SHARD -> stripSuffix(id, "_shard", "_prism", "_crystal");
            case FIBERS -> stripSuffix(id, "_fibers", "_fiber");
            case SEED -> stripSuffix(id, "_seeds", "_seed");
            case DEEPSLATE_ORE -> stripPrefixAndSuffix(id, "deepslate_", "_ore");
            case NETHER_ORE -> stripPrefixAndSuffix(id, "nether_", "_ore");
            case END_ORE -> stripPrefixAndSuffix(id, "end_", "_ore");
            case RAW_BLOCK -> {
                String stripped = stripSuffix(id, "_block");
                yield stripped != null && stripped.startsWith("raw_") && stripped.length() > 4 ? stripped : null;
            }
            case CRYSTAL_BLOCK -> stripSuffix(id, "_crystal_block", "_block");
            case STORAGE_BLOCK -> stripSuffix(id, "_block");
            default -> stripSuffix(id, "_" + item.form().name().toLowerCase(java.util.Locale.ROOT));
        };
    }

    private static String stripPrefixAndSuffix(String id, String prefix, String suffix) {
        String core = id.startsWith(prefix) && id.length() > prefix.length() ? id.substring(prefix.length()) : id;
        return stripSuffix(core, suffix);
    }

    private static String stripSuffix(String id, String... suffixes) {
        for (String suffix : suffixes) {
            if (id.endsWith(suffix) && id.length() > suffix.length()) {
                return id.substring(0, id.length() - suffix.length());
            }
        }
        return null;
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
