package com.itmecasey.barelycore.api.loot;

import com.itmecasey.barelycore.internal.LootAdditions;
import java.util.Objects;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.storage.loot.LootTable;

/** Adds to loot tables a mod does not own. Call while the mod is being constructed. */
public final class BarelyCoreLoot {
    private BarelyCoreLoot() {}

    /**
     * Rolls {@code added} as one more pool of {@code target} whenever that table is loaded. Chances, tools, biomes and
     * the items are conditions and entries of {@code added}, so data packs and scripts can change them.
     */
    public static void addTable(Identifier target, Identifier added) {
        LootAdditions.add(Objects.requireNonNull(target, "target"),
                ResourceKey.create(Registries.LOOT_TABLE, Objects.requireNonNull(added, "added")));
    }
}
