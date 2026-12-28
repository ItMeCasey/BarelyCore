package com.itmecasey.barelycore.internal.compat;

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
import net.minecraft.world.level.block.sounds.AmbientLeavesBlockSoundPlayer;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Version-specific flora block/grower factories for Minecraft 26.3. */
public final class FloraCompat {
    private FloraCompat() { }

    public static TreeGrower treeGrower(String name, Identifier featureId) {
        var key = ResourceKey.create(Registries.FEATURE, featureId);
        return new TreeGrower(name, WeightedList.of(key), WeightedList.of(), WeightedList.of(), key);
    }

    public static Block leavesBlock(BlockBehaviour.Properties properties) {
        return new LeavesBlock(AmbientLeavesBlockSoundPlayer.noAmbientSound(), properties);
    }

    public static SoundEvent axeStripSound() {
        return SoundEvents.AXE_STRIP.value();
    }

    public static SoundEvent metalPlaceSound() {
        return SoundEvents.METAL_PLACE;
    }

    public static SoundEvent metalBreakSound() {
        return SoundEvents.METAL_BREAK;
    }

    /** Whether the game keeps compost chances in its own map; here an item holds its chance as a component. */
    public static final boolean COMPOST_MAP = false;

    public static void registerCompostable(Item item, float chance) {
        // see ItemComponentsMixin
    }

    /** Sets the compost component, which has one of five chances the game names; the closest is used. */
    public static void compostable(net.minecraft.core.component.DataComponentMap.Builder components, float chance) {
        var layers = chance <= 0.4F ? net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders.COMPOSTABLE_LOW
                : chance <= 0.575F ? net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders.COMPOSTABLE_LOW_MEDIUM
                : chance <= 0.75F ? net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders.COMPOSTABLE_MEDIUM
                : chance <= 0.925F ? net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders.COMPOSTABLE_MEDIUM_HIGH
                : net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders.COMPOSTABLE_ALWAYS_ADD_ONE;
        components.set(net.minecraft.core.component.DataComponents.COMPOSTABLE, new net.minecraft.world.item.component.Compostable(layers));
    }

    /** Sets the cooking fuel component with a constant burn time in ticks and 1.0x speed multiplier. */
    public static void fuel(net.minecraft.core.component.DataComponentMap.Builder components, int ticks) {
        components.set(
                net.minecraft.core.component.DataComponents.COOKING_FUEL,
                new net.minecraft.world.item.component.CookingFuel(
                        new net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt.Constant(ticks),
                        new net.minecraft.world.level.storage.loot.providers.number.floats.ResolvableFloat.Constant(1.0F)
                ));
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
