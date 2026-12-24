package com.itmecasey.barelycore.api.flora;

import com.mojang.serialization.MapCodec;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * Runtime Minecraft block and item factories for {@link TreeSpec}, {@link CropSpec}, {@link PlantSpec},
 * and {@link FlowerSpec}, so players can plant, bone-meal, and grow them in-world as well as find them in biomes.
 */
public final class FloraBlocks {
    private static final ThreadLocal<IntegerProperty> PENDING_CROP_AGE = new ThreadLocal<>();

    private FloraBlocks() { }

    /** Creates the log, stripped log, planks, leaves, sapling (wired to {@link TreeSpec#featureId()}), and their {@link BlockItem}s. */
    public static TreeBlocks createTree(TreeSpec spec) {
        Objects.requireNonNull(spec, "spec");
        String ns = spec.namespace();
        ResourceLocation logId = ResourceLocation.fromNamespaceAndPath(ns, spec.logId());
        ResourceLocation strippedLogId = ResourceLocation.fromNamespaceAndPath(ns, spec.strippedLogId());
        ResourceLocation planksId = ResourceLocation.fromNamespaceAndPath(ns, spec.planksId());
        ResourceLocation leavesId = ResourceLocation.fromNamespaceAndPath(ns, spec.leavesId());
        ResourceLocation saplingId = ResourceLocation.fromNamespaceAndPath(ns, spec.saplingId());
        ResourceLocation featureId = ResourceLocation.fromNamespaceAndPath(ns, spec.featureId());

        Block log = new RotatedPillarBlock(blockProps(Blocks.OAK_LOG));
        Block strippedLog = new RotatedPillarBlock(blockProps(Blocks.STRIPPED_OAK_LOG));
        Block planks = new Block(blockProps(Blocks.OAK_PLANKS));
        Block leaves = new LeavesBlock(blockProps(Blocks.OAK_LEAVES));
        Block sapling = createSaplingBlock(ns + ":" + spec.woodName(), featureId);

        return new TreeBlocks(
                logId, log, blockItem(log),
                strippedLogId, strippedLog, blockItem(strippedLog),
                planksId, planks, blockItem(planks),
                leavesId, leaves, blockItem(leaves),
                saplingId, sapling, blockItem(sapling));
    }

    /** Creates a {@link CropBlock} honoring {@link CropSpec#maxAge()} and a seed {@link BlockItem} that plants it. */
    public static CropBlocks createCrop(CropSpec spec) {
        Objects.requireNonNull(spec, "spec");
        String ns = spec.namespace();
        ResourceLocation cropId = ResourceLocation.fromNamespaceAndPath(ns, spec.id());
        ResourceLocation seedId = ResourceLocation.fromNamespaceAndPath(ns, spec.seedId());

        IntegerProperty ageProp = ageProperty(spec.maxAge());
        AtomicReference<Item> seedRef = new AtomicReference<>();
        Block crop;
        PENDING_CROP_AGE.set(ageProp);
        try {
            crop = new CustomCropBlock(blockProps(Blocks.WHEAT), ageProp, spec.maxAge(), seedRef::get);
        } finally {
            PENDING_CROP_AGE.remove();
        }
        Item seedItem = blockItem(crop);
        seedRef.set(seedItem);
        return new CropBlocks(cropId, crop, seedId, seedItem);
    }

    /** Creates a plant block and its {@link BlockItem}. */
    public static PlantBlocks createPlant(PlantSpec spec) {
        Objects.requireNonNull(spec, "spec");
        ResourceLocation plantId = ResourceLocation.fromNamespaceAndPath(spec.namespace(), spec.id());
        Block plant = createPlantBlock();
        return new PlantBlocks(plantId, plant, blockItem(plant));
    }

    /** Creates a {@link FlowerBlock} (with default suspicious stew effect), optional potted block, and {@link BlockItem}. */
    public static FlowerBlocks createFlower(FlowerSpec spec) {
        return createFlower(spec, MobEffects.SATURATION, 0.35F);
    }

    /** Creates a {@link FlowerBlock} with the given suspicious stew effect, optional potted block, and {@link BlockItem}. */
    @SuppressWarnings("deprecation") // NeoForge's replacement does not exist on the other loaders, and this class is shared
    public static FlowerBlocks createFlower(FlowerSpec spec, Holder<MobEffect> stewEffect, float stewDurationSeconds) {
        Objects.requireNonNull(spec, "spec");
        Objects.requireNonNull(stewEffect, "stewEffect");
        String ns = spec.namespace();
        ResourceLocation flowerId = ResourceLocation.fromNamespaceAndPath(ns, spec.id());
        Block flower = new FlowerBlock(stewEffect, stewDurationSeconds, blockProps(Blocks.POPPY));
        ResourceLocation pottedId = spec.potted() ? ResourceLocation.fromNamespaceAndPath(ns, "potted_" + spec.id()) : null;
        Block potted = spec.potted() ? new FlowerPotBlock(flower, blockProps(Blocks.POTTED_POPPY)) : null;
        return new FlowerBlocks(flowerId, flower, blockItem(flower), pottedId, potted);
    }

    static Block createSaplingBlock(String name, ResourceLocation featureId) {
        var key = ResourceKey.create(Registries.CONFIGURED_FEATURE, featureId);
        var grower = new TreeGrower(name, Optional.empty(), Optional.of(key), Optional.empty());
        return new CustomSaplingBlock(grower, blockProps(Blocks.OAK_SAPLING));
    }

    static Block createCropBlock(int maxAge, Supplier<Item> seedSupplier) {
        IntegerProperty ageProp = ageProperty(maxAge);
        PENDING_CROP_AGE.set(ageProp);
        try {
            return new CustomCropBlock(blockProps(Blocks.WHEAT), ageProp, maxAge, seedSupplier);
        } finally {
            PENDING_CROP_AGE.remove();
        }
    }

    static Block createPlantBlock() {
        return new SimplePlantBlock(blockProps(Blocks.SHORT_GRASS));
    }

    static BlockBehaviour.Properties blockProps(Block template) {
        return BlockBehaviour.Properties.ofFullCopy(template);
    }

    static Item blockItem(Block block) {
        return new BlockItem(block, new Item.Properties());
    }

    private static IntegerProperty ageProperty(int maxAge) {
        return switch (maxAge) {
            case 1 -> BlockStateProperties.AGE_1;
            case 2 -> BlockStateProperties.AGE_2;
            case 3 -> BlockStateProperties.AGE_3;
            case 4 -> BlockStateProperties.AGE_4;
            case 5 -> BlockStateProperties.AGE_5;
            case 7 -> BlockStateProperties.AGE_7;
            case 15 -> BlockStateProperties.AGE_15;
            case 25 -> BlockStateProperties.AGE_25;
            default -> IntegerProperty.create("age", 0, maxAge);
        };
    }

    private static final class CustomSaplingBlock extends SaplingBlock {
        CustomSaplingBlock(TreeGrower grower, Properties properties) {
            super(grower, properties);
        }
    }

    private static final class SimplePlantBlock extends BushBlock {
        private static final MapCodec<SimplePlantBlock> CODEC = simpleCodec(SimplePlantBlock::new);

        SimplePlantBlock(Properties properties) {
            super(properties);
        }

        @Override
        protected MapCodec<? extends BushBlock> codec() {
            return CODEC;
        }
    }

    private static final class CustomCropBlock extends CropBlock {
        private final IntegerProperty ageProperty;
        private final int maxAge;
        private final Supplier<Item> seedSupplier;

        CustomCropBlock(Properties properties, IntegerProperty ageProperty, int maxAge, Supplier<Item> seedSupplier) {
            super(properties);
            this.ageProperty = ageProperty;
            this.maxAge = maxAge;
            this.seedSupplier = seedSupplier;
        }

        @Override
        protected IntegerProperty getAgeProperty() {
            return ageProperty != null ? ageProperty : PENDING_CROP_AGE.get();
        }

        @Override
        public int getMaxAge() {
            return maxAge;
        }

        @Override
        protected ItemLike getBaseSeedId() {
            return seedSupplier.get();
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(getAgeProperty());
        }
    }

    public record TreeBlocks(
            ResourceLocation logId, Block log, Item logItem,
            ResourceLocation strippedLogId, Block strippedLog, Item strippedLogItem,
            ResourceLocation planksId, Block planks, Item planksItem,
            ResourceLocation leavesId, Block leaves, Item leavesItem,
            ResourceLocation saplingId, Block sapling, Item saplingItem
    ) {
        public void registerAll(BiConsumer<ResourceLocation, Block> blockRegistrar, BiConsumer<ResourceLocation, Item> itemRegistrar) {
            blockRegistrar.accept(logId, log);
            blockRegistrar.accept(strippedLogId, strippedLog);
            blockRegistrar.accept(planksId, planks);
            blockRegistrar.accept(leavesId, leaves);
            blockRegistrar.accept(saplingId, sapling);
            itemRegistrar.accept(logId, logItem);
            itemRegistrar.accept(strippedLogId, strippedLogItem);
            itemRegistrar.accept(planksId, planksItem);
            itemRegistrar.accept(leavesId, leavesItem);
            itemRegistrar.accept(saplingId, saplingItem);
        }
    }

    public record CropBlocks(ResourceLocation cropId, Block crop, ResourceLocation seedId, Item seedItem) {
        public void registerAll(BiConsumer<ResourceLocation, Block> blockRegistrar, BiConsumer<ResourceLocation, Item> itemRegistrar) {
            blockRegistrar.accept(cropId, crop);
            itemRegistrar.accept(seedId, seedItem);
        }
    }

    public record PlantBlocks(ResourceLocation plantId, Block plant, Item plantItem) {
        public void registerAll(BiConsumer<ResourceLocation, Block> blockRegistrar, BiConsumer<ResourceLocation, Item> itemRegistrar) {
            blockRegistrar.accept(plantId, plant);
            itemRegistrar.accept(plantId, plantItem);
        }
    }

    public record FlowerBlocks(
            ResourceLocation flowerId, Block flower, Item flowerItem,
            ResourceLocation pottedId, Block potted
    ) {
        public void registerAll(BiConsumer<ResourceLocation, Block> blockRegistrar, BiConsumer<ResourceLocation, Item> itemRegistrar) {
            blockRegistrar.accept(flowerId, flower);
            if (pottedId != null && potted != null) {
                blockRegistrar.accept(pottedId, potted);
            }
            itemRegistrar.accept(flowerId, flowerItem);
        }
    }
}
