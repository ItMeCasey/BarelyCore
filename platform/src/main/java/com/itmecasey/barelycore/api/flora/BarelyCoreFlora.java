package com.itmecasey.barelycore.api.flora;

import com.itmecasey.barelycore.api.event.BarelyCoreEvents;
import com.itmecasey.barelycore.api.registration.BarelyCoreRegistrations;
import com.itmecasey.barelycore.internal.Compostables;
import com.itmecasey.barelycore.internal.Fuels;
import com.itmecasey.barelycore.internal.compat.FloraCompat;
import com.itmecasey.barelycore.internal.platform.Platform;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.GenerationStep;

/**
 * Loader-agnostic registration entry point for {@link TreeSpec}, {@link CropSpec}, {@link PlantSpec},
 * and {@link FlowerSpec}. Registers blocks and items through {@link BarelyCoreRegistrations} and hooks
 * biome spawning through {@link Platform#addBiomeFeature} on loaders that need runtime registration (Fabric).
 * Call during mod construction from common code.
 */
public final class BarelyCoreFlora {
    private static final AtomicBoolean STRIP_HOOK_INSTALLED = new AtomicBoolean();
    private static final Map<Supplier<? extends Block>, Supplier<? extends Block>> STRIPPABLES = new ConcurrentHashMap<>();

    private BarelyCoreFlora() { }

    /**
     * Adds a placed feature to biomes ({@code #tag} or ids) in a generation step. It does something on Fabric only:
     * on Forge and NeoForge ship a biome modifier file for the same feature as well.
     */
    public static void addBiomeFeature(net.minecraft.resources.Identifier placedFeature, java.util.List<String> biomes,
            net.minecraft.world.level.levelgen.GenerationStep.Decoration step) {
        Platform.get().addBiomeFeature(placedFeature, biomes, step);
    }

    /** Allows right-clicking {@code log} with any axe to strip it into {@code strippedLog} while preserving axis. */
    public static void strippable(Supplier<? extends Block> log, Supplier<? extends Block> strippedLog) {
        Objects.requireNonNull(log, "log");
        Objects.requireNonNull(strippedLog, "strippedLog");
        STRIPPABLES.put(log, strippedLog);
        if (STRIP_HOOK_INSTALLED.compareAndSet(false, true)) {
            BarelyCoreEvents.rightClickBlock((player, level, hand, hit) -> {
                ItemStack stack = player.getItemInHand(hand);
                if (!player.mayBuild() || !stack.is(ItemTags.AXES)) return InteractionResult.PASS;
                BlockState state = level.getBlockState(hit.getBlockPos());
                for (var entry : STRIPPABLES.entrySet()) {
                    if (state.is(entry.getKey().get())) {
                        BlockState next = entry.getValue().get().defaultBlockState();
                        if (state.hasProperty(RotatedPillarBlock.AXIS) && next.hasProperty(RotatedPillarBlock.AXIS)) {
                            next = next.setValue(RotatedPillarBlock.AXIS, state.getValue(RotatedPillarBlock.AXIS));
                        }
                        level.playSound(player, hit.getBlockPos(), FloraCompat.axeStripSound(), SoundSource.BLOCKS, 1.0F, 1.0F);
                        if (!level.isClientSide()) {
                            level.setBlock(hit.getBlockPos(), next, Block.UPDATE_ALL_IMMEDIATE);
                            stack.hurtAndBreak(1, player, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
                        }
                        return InteractionResult.SUCCESS;
                    }
                }
                return InteractionResult.PASS;
            });
        }
    }

    /** Registers an item as compostable with the given fill chance ({@code 0..1}). */
    public static void compostable(Supplier<? extends ItemLike> item, float chance) {
        Objects.requireNonNull(item, "item");
        Compostables.add(item, chance);
    }

    /**
     * Registers an item as furnace fuel with the given burn time in ticks ({@code 200} = 1 item smelted).
     * Applied via {@code DataComponents.COOKING_FUEL} on Minecraft 26.3+ (where Fabric removed {@code FuelRegistryEvents}).
     */
    public static void fuel(Supplier<? extends ItemLike> item, int ticks) {
        Fuels.add(item, ticks);
    }

    /** Makes a block catch fire and burn, with the odds Minecraft uses: planks are {@code 5, 20} and leaves {@code 30, 60}. */
    public static void flammable(Supplier<? extends Block> block, int igniteOdds, int burnOdds) {
        Objects.requireNonNull(block, "block");
        Platform.get().flammable(block, igniteOdds, burnOdds);
    }

    /** Hooks an ore {@code placed_feature} into matching biomes on loaders that require runtime registration (Fabric). */
    public static void registerOreSpawn(Identifier placedFeatureId, BiomeSpawn spawn) {
        Objects.requireNonNull(placedFeatureId, "placedFeatureId");
        Objects.requireNonNull(spawn, "spawn");
        Platform.get().addBiomeFeature(placedFeatureId, spawn.biomes(), GenerationStep.Decoration.UNDERGROUND_ORES);
    }

    /** Registers a tree wood-set (log, stripped log, planks, leaves, sapling + items) and hooks biome spawning if configured. */
    public static RegisteredTree register(TreeSpec spec) {
        Objects.requireNonNull(spec, "spec");
        String ns = spec.namespace();
        Identifier featureId = Identifier.fromNamespaceAndPath(ns, spec.featureId());

        Supplier<Block> log = BarelyCoreRegistrations.register(ns, Registries.BLOCK, spec.logId(),
                id -> new RotatedPillarBlock(FloraBlocks.blockProps(id, Blocks.OAK_LOG)));
        Supplier<Block> strippedLog = BarelyCoreRegistrations.register(ns, Registries.BLOCK, spec.strippedLogId(),
                id -> new RotatedPillarBlock(FloraBlocks.blockProps(id, Blocks.STRIPPED_OAK_LOG)));
        Supplier<Block> planks = BarelyCoreRegistrations.register(ns, Registries.BLOCK, spec.planksId(),
                id -> new Block(FloraBlocks.blockProps(id, Blocks.OAK_PLANKS)));
        Supplier<Block> leaves = BarelyCoreRegistrations.register(ns, Registries.BLOCK, spec.leavesId(),
                id -> FloraCompat.leavesBlock(FloraBlocks.blockProps(id, Blocks.OAK_LEAVES)));
        Supplier<Block> sapling = BarelyCoreRegistrations.register(ns, Registries.BLOCK, spec.saplingId(),
                id -> new SaplingBlock(
                        FloraCompat.treeGrower(ns + ":" + spec.woodName(), featureId),
                        FloraBlocks.blockProps(id, Blocks.OAK_SAPLING)));

        Supplier<Item> logItem = BarelyCoreRegistrations.register(ns, Registries.ITEM, spec.logId(),
                id -> FloraBlocks.blockItem(id, log.get()));
        Supplier<Item> strippedLogItem = BarelyCoreRegistrations.register(ns, Registries.ITEM, spec.strippedLogId(),
                id -> FloraBlocks.blockItem(id, strippedLog.get()));
        Supplier<Item> planksItem = BarelyCoreRegistrations.register(ns, Registries.ITEM, spec.planksId(),
                id -> FloraBlocks.blockItem(id, planks.get()));
        Supplier<Item> leavesItem = BarelyCoreRegistrations.register(ns, Registries.ITEM, spec.leavesId(),
                id -> FloraBlocks.blockItem(id, leaves.get()));
        Supplier<Item> saplingItem = BarelyCoreRegistrations.register(ns, Registries.ITEM, spec.saplingId(),
                id -> FloraBlocks.blockItem(id, sapling.get()));

        strippable(log, strippedLog);
        compostable(leavesItem, 0.3F);
        compostable(saplingItem, 0.3F);
        flammable(log, 5, 5);
        flammable(strippedLog, 5, 5);
        flammable(planks, 5, 20);
        flammable(leaves, 30, 60);
        if (spec.biomeSpawn() != null) {
            Platform.get().addBiomeFeature(featureId, spec.biomeSpawn().biomes());
        }
        return new RegisteredTree(log, logItem, strippedLog, strippedLogItem, planks, planksItem,
                leaves, leavesItem, sapling, saplingItem);
    }

    /** Registers a crop block and its seed item, and hooks wild biome spawning if configured. */
    public static RegisteredCrop register(CropSpec spec) {
        Objects.requireNonNull(spec, "spec");
        String ns = spec.namespace();
        AtomicReference<Supplier<Item>> seedSupplierRef = new AtomicReference<>();

        Supplier<Block> crop = BarelyCoreRegistrations.register(ns, Registries.BLOCK, spec.id(),
                id -> FloraBlocks.createCropBlock(id, spec.maxAge(), () -> seedSupplierRef.get().get()));
        Supplier<Item> seedItem = BarelyCoreRegistrations.register(ns, Registries.ITEM, spec.seedId(),
                id -> FloraBlocks.blockItem(id, crop.get()));
        seedSupplierRef.set(seedItem);

        compostable(seedItem, 0.3F);
        if (spec.biomeSpawn() != null) {
            Platform.get().addBiomeFeature(
                    Identifier.fromNamespaceAndPath(ns, spec.id() + "_patch"), spec.biomeSpawn().biomes());
        }
        return new RegisteredCrop(crop, seedItem);
    }

    /** Registers a plant block and its item, and hooks biome spawning if configured. */
    public static RegisteredPlant register(PlantSpec spec) {
        Objects.requireNonNull(spec, "spec");
        String ns = spec.namespace();
        Supplier<Block> plant = BarelyCoreRegistrations.register(ns, Registries.BLOCK, spec.id(),
                FloraBlocks::createPlantBlock);
        Supplier<Item> item = BarelyCoreRegistrations.register(ns, Registries.ITEM, spec.id(),
                id -> FloraBlocks.blockItem(id, plant.get()));
        compostable(item, 0.65F);
        flammable(plant, 60, 100);
        if (spec.biomeSpawn() != null) {
            Platform.get().addBiomeFeature(
                    Identifier.fromNamespaceAndPath(ns, spec.id() + "_patch"), spec.biomeSpawn().biomes());
        }
        return new RegisteredPlant(plant, item);
    }

    /** Registers a flower block (default suspicious stew effect), optional potted block, item, and biome spawning. */
    public static RegisteredFlower register(FlowerSpec spec) {
        return register(spec, MobEffects.SATURATION, 0.35F);
    }

    /** Registers a flower block with the given suspicious stew effect, optional potted block, item, and biome spawning. */
    @SuppressWarnings("deprecation") // NeoForge's replacement does not exist on the other loaders, and this class is shared
    public static RegisteredFlower register(FlowerSpec spec, Holder<MobEffect> stewEffect, float stewDurationSeconds) {
        Objects.requireNonNull(spec, "spec");
        Objects.requireNonNull(stewEffect, "stewEffect");
        String ns = spec.namespace();
        Supplier<Block> flower = BarelyCoreRegistrations.register(ns, Registries.BLOCK, spec.id(),
                id -> new FlowerBlock(stewEffect, stewDurationSeconds, FloraBlocks.blockProps(id, Blocks.POPPY)));
        Supplier<Block> potted = spec.potted()
                ? BarelyCoreRegistrations.register(ns, Registries.BLOCK, "potted_" + spec.id(),
                        id -> new FlowerPotBlock(flower.get(), FloraBlocks.blockProps(id, Blocks.POTTED_POPPY)))
                : null;
        Supplier<Item> item = BarelyCoreRegistrations.register(ns, Registries.ITEM, spec.id(),
                id -> FloraBlocks.blockItem(id, flower.get()));
        compostable(item, 0.65F);
        flammable(flower, 60, 100);
        if (spec.biomeSpawn() != null) {
            Platform.get().addBiomeFeature(
                    Identifier.fromNamespaceAndPath(ns, spec.id() + "_patch"), spec.biomeSpawn().biomes());
        }
        return new RegisteredFlower(flower, item, potted);
    }

    public record RegisteredTree(
            Supplier<Block> log, Supplier<Item> logItem,
            Supplier<Block> strippedLog, Supplier<Item> strippedLogItem,
            Supplier<Block> planks, Supplier<Item> planksItem,
            Supplier<Block> leaves, Supplier<Item> leavesItem,
            Supplier<Block> sapling, Supplier<Item> saplingItem
    ) { }

    public record RegisteredCrop(Supplier<Block> crop, Supplier<Item> seedItem) { }

    public record RegisteredPlant(Supplier<Block> plant, Supplier<Item> item) { }

    public record RegisteredFlower(Supplier<Block> flower, Supplier<Item> item, Supplier<Block> potted) { }
}
