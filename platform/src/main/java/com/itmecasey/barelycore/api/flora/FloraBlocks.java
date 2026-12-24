package com.itmecasey.barelycore.api.flora;

import com.itmecasey.barelycore.internal.compat.FloraCompat;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SaplingBlock;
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
        Identifier logId = Identifier.fromNamespaceAndPath(ns, spec.logId());
        Identifier strippedLogId = Identifier.fromNamespaceAndPath(ns, spec.strippedLogId());
        Identifier planksId = Identifier.fromNamespaceAndPath(ns, spec.planksId());
        Identifier leavesId = Identifier.fromNamespaceAndPath(ns, spec.leavesId());
        Identifier saplingId = Identifier.fromNamespaceAndPath(ns, spec.saplingId());
        Identifier featureId = Identifier.fromNamespaceAndPath(ns, spec.featureId());

        Block log = new RotatedPillarBlock(blockProps(logId, Blocks.OAK_LOG));
        Block strippedLog = new RotatedPillarBlock(blockProps(strippedLogId, Blocks.STRIPPED_OAK_LOG));
        Block planks = new Block(blockProps(planksId, Blocks.OAK_PLANKS));
        Block leaves = FloraCompat.leavesBlock(blockProps(leavesId, Blocks.OAK_LEAVES));
        Block sapling = new SaplingBlock(
                FloraCompat.treeGrower(ns + ":" + spec.woodName(), featureId),
                blockProps(saplingId, Blocks.OAK_SAPLING));

        return new TreeBlocks(
                logId, log, blockItem(logId, log),
                strippedLogId, strippedLog, blockItem(strippedLogId, strippedLog),
                planksId, planks, blockItem(planksId, planks),
                leavesId, leaves, blockItem(leavesId, leaves),
                saplingId, sapling, blockItem(saplingId, sapling));
    }

    /** Creates a {@link CropBlock} honoring {@link CropSpec#maxAge()} and a seed {@link BlockItem} that plants it. */
    public static CropBlocks createCrop(CropSpec spec) {
        Objects.requireNonNull(spec, "spec");
        String ns = spec.namespace();
        Identifier cropId = Identifier.fromNamespaceAndPath(ns, spec.id());
        Identifier seedId = Identifier.fromNamespaceAndPath(ns, spec.seedId());

        IntegerProperty ageProp = ageProperty(spec.maxAge());
        AtomicReference<Item> seedRef = new AtomicReference<>();
        Block crop;
        PENDING_CROP_AGE.set(ageProp);
        try {
            crop = new CustomCropBlock(blockProps(cropId, Blocks.WHEAT), ageProp, spec.maxAge(), seedRef::get);
        } finally {
            PENDING_CROP_AGE.remove();
        }
        Item seedItem = blockItem(seedId, crop);
        seedRef.set(seedItem);
        return new CropBlocks(cropId, crop, seedId, seedItem);
    }

    /** Creates a plant block and its {@link BlockItem}. */
    public static PlantBlocks createPlant(PlantSpec spec) {
        Objects.requireNonNull(spec, "spec");
        Identifier plantId = Identifier.fromNamespaceAndPath(spec.namespace(), spec.id());
        Block plant = FloraCompat.simplePlantBlock(blockProps(plantId, Blocks.SHORT_GRASS));
        return new PlantBlocks(plantId, plant, blockItem(plantId, plant));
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
        Identifier flowerId = Identifier.fromNamespaceAndPath(ns, spec.id());
        Block flower = new FlowerBlock(stewEffect, stewDurationSeconds, blockProps(flowerId, Blocks.POPPY));
        Identifier pottedId = spec.potted() ? Identifier.fromNamespaceAndPath(ns, "potted_" + spec.id()) : null;
        Block potted = spec.potted() ? new FlowerPotBlock(flower, blockProps(pottedId, Blocks.POTTED_POPPY)) : null;
        return new FlowerBlocks(flowerId, flower, blockItem(flowerId, flower), pottedId, potted);
    }

    static Block createCropBlock(Identifier cropId, int maxAge, Supplier<Item> seedSupplier) {
        IntegerProperty ageProp = ageProperty(maxAge);
        PENDING_CROP_AGE.set(ageProp);
        try {
            return new CustomCropBlock(blockProps(cropId, Blocks.WHEAT), ageProp, maxAge, seedSupplier);
        } finally {
            PENDING_CROP_AGE.remove();
        }
    }

    static Block createPlantBlock(Identifier plantId) {
        return FloraCompat.simplePlantBlock(blockProps(plantId, Blocks.SHORT_GRASS));
    }

    static BlockBehaviour.Properties blockProps(Identifier id, Block template) {
        return BlockBehaviour.Properties.ofFullCopy(template).setId(ResourceKey.create(Registries.BLOCK, id));
    }

    static Item blockItem(Identifier id, Block block) {
        return new BlockItem(block, new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)));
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
            Identifier logId, Block log, Item logItem,
            Identifier strippedLogId, Block strippedLog, Item strippedLogItem,
            Identifier planksId, Block planks, Item planksItem,
            Identifier leavesId, Block leaves, Item leavesItem,
            Identifier saplingId, Block sapling, Item saplingItem
    ) {
        public void registerAll(BiConsumer<Identifier, Block> blockRegistrar, BiConsumer<Identifier, Item> itemRegistrar) {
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

    public record CropBlocks(Identifier cropId, Block crop, Identifier seedId, Item seedItem) {
        public void registerAll(BiConsumer<Identifier, Block> blockRegistrar, BiConsumer<Identifier, Item> itemRegistrar) {
            blockRegistrar.accept(cropId, crop);
            itemRegistrar.accept(seedId, seedItem);
        }
    }

    public record PlantBlocks(Identifier plantId, Block plant, Item plantItem) {
        public void registerAll(BiConsumer<Identifier, Block> blockRegistrar, BiConsumer<Identifier, Item> itemRegistrar) {
            blockRegistrar.accept(plantId, plant);
            itemRegistrar.accept(plantId, plantItem);
        }
    }

    public record FlowerBlocks(
            Identifier flowerId, Block flower, Item flowerItem,
            Identifier pottedId, Block potted
    ) {
        public void registerAll(BiConsumer<Identifier, Block> blockRegistrar, BiConsumer<Identifier, Item> itemRegistrar) {
            blockRegistrar.accept(flowerId, flower);
            if (pottedId != null && potted != null) {
                blockRegistrar.accept(pottedId, potted);
            }
            itemRegistrar.accept(flowerId, flowerItem);
        }
    }
}
