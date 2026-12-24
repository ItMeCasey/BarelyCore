package com.itmecasey.barelycore.internal;

import com.mojang.serialization.MapCodec;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntry;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;

/**
 * A pool that rolls another loot table, found by its key when the roll happens. Vanilla's reference entry wants a holder
 * here, and a table load event has no registry to get one from.
 */
final class LootReference {
    private LootReference() {}

    static LootPool.Builder pool(ResourceKey<LootTable> table) {
        return LootPool.lootPool().add(new Builder(table));
    }

    private static final class Builder extends LootPoolEntryContainer.Builder<Builder> {
        private final ResourceKey<LootTable> table;

        private Builder(ResourceKey<LootTable> table) {
            this.table = table;
        }

        @Override
        protected Builder getThis() {
            return this;
        }

        @Override
        public LootPoolEntryContainer build() {
            return new Entry(table);
        }
    }

    private static final class Entry extends LootPoolEntryContainer implements LootPoolEntry {
        private final ResourceKey<LootTable> table;

        private Entry(ResourceKey<LootTable> table) {
            super(Optional.empty(), Optional.empty());
            this.table = table;
        }

        @Override
        protected boolean expandRaw(LootContext context, Consumer<LootPoolEntry> output) {
            output.accept(this);
            return true;
        }

        @Override
        public int getWeight(float luck) {
            return 1;
        }

        @SuppressWarnings("deprecation") // as the game's own nested tables do; NeoForge changes the loot of the outer table
        @Override
        public void createItemStack(Consumer<ItemStack> output, LootContext context) {
            context.getLevel().getServer().reloadableRegistries().getLootTable(table).getRandomItemsRaw(context, output);
        }

        @Override
        public MapCodec<Entry> codec() {
            return MapCodec.unit(this);
        }
    }
}
