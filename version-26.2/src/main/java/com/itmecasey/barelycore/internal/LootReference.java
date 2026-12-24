package com.itmecasey.barelycore.internal;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.NestedLootTable;

/** A pool that rolls another loot table. */
final class LootReference {
    private LootReference() {}

    static LootPool.Builder pool(ResourceKey<LootTable> table) {
        return LootPool.lootPool().add(NestedLootTable.lootTableReference(table));
    }
}
