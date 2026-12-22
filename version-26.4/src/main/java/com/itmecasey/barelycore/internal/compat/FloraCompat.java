package com.itmecasey.barelycore.internal.compat;

import java.util.Optional;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Version-specific flora block/grower factories for Minecraft 26.4. */
public final class FloraCompat {
    private FloraCompat() { }

    public static TreeGrower treeGrower(String name, Identifier featureId) {
        var key = ResourceKey.create(Registries.FEATURE, featureId);
        return new TreeGrower(WeightedList.of(key), WeightedList.of(), WeightedList.of(), key);
    }

    public static Block leavesBlock(BlockBehaviour.Properties properties) {
        return new LeavesBlock(Optional.empty(), properties);
    }

    public static SoundEvent axeStripSound() {
        return SoundEvents.AXE_STRIP.value();
    }

    public static SoundEvent metalPlaceSound() {
        return SoundEvents.METAL.placeSound().orElseThrow().value();
    }

    public static SoundEvent metalBreakSound() {
        return SoundEvents.METAL.breakSound().orElseThrow().value();
    }

    /** MC 26.4+ replaced ComposterBlock.COMPOSTABLES with data-driven DataComponents.COMPOSTABLE. */
    public static void registerCompostable(Item item, float chance) {
        // No-op at runtime; set DataComponents.COMPOSTABLE on the item definition in 26.4+.
    }

    public static Block simplePlantBlock(BlockBehaviour.Properties properties) {
        return new SimplePlantBlock(properties);
    }

    private static final class SimplePlantBlock extends VegetationBlock {
        SimplePlantBlock(Properties properties) {
            super(properties);
        }
    }
}
