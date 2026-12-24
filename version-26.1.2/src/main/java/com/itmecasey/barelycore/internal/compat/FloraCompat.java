package com.itmecasey.barelycore.internal.compat;

import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.TintedParticleLeavesBlock;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Version-specific flora block/grower factories for Minecraft 26.1.2. */
public final class FloraCompat {
    private FloraCompat() { }

    public static TreeGrower treeGrower(String name, Identifier featureId) {
        var key = ResourceKey.create(Registries.CONFIGURED_FEATURE, featureId);
        return new TreeGrower(name, Optional.empty(), Optional.of(key), Optional.empty());
    }

    public static Block leavesBlock(BlockBehaviour.Properties properties) {
        return new TintedParticleLeavesBlock(0.01F, properties);
    }

    public static SoundEvent axeStripSound() {
        return SoundEvents.AXE_STRIP;
    }

    public static SoundEvent metalPlaceSound() {
        return SoundEvents.METAL_PLACE;
    }

    public static SoundEvent metalBreakSound() {
        return SoundEvents.METAL_BREAK;
    }

    /** Whether the game keeps compost chances in its own map. */
    public static final boolean COMPOST_MAP = true;

    @SuppressWarnings("deprecation") // only NeoForge marks it, and NeoForge has its own list, which NeoForgeCompost fills
    public static void registerCompostable(Item item, float chance) {
        ComposterBlock.COMPOSTABLES.put(item, chance);
    }

    public static Block simplePlantBlock(BlockBehaviour.Properties properties) {
        return new SimplePlantBlock(properties);
    }

    private static final class SimplePlantBlock extends VegetationBlock {
        private static final MapCodec<SimplePlantBlock> CODEC = simpleCodec(SimplePlantBlock::new);

        SimplePlantBlock(Properties properties) {
            super(properties);
        }

        @Override
        protected MapCodec<? extends VegetationBlock> codec() {
            return CODEC;
        }
    }
}
