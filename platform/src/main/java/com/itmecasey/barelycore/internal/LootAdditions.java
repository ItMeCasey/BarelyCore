package com.itmecasey.barelycore.internal;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;

/** The pools mods have asked to add to other loot tables; each loader's table load event reads them. */
public final class LootAdditions {
    private static final Map<Identifier, List<ResourceKey<LootTable>>> ADDED = new ConcurrentHashMap<>();

    private LootAdditions() {}

    public static void add(Identifier target, ResourceKey<LootTable> table) {
        ADDED.computeIfAbsent(target, key -> new CopyOnWriteArrayList<>()).add(table);
    }

    public static void apply(Identifier target, Consumer<LootPool.Builder> pools) {
        for (ResourceKey<LootTable> table : ADDED.getOrDefault(target, List.of())) {
            pools.accept(LootReference.pool(table));
        }
    }
}
