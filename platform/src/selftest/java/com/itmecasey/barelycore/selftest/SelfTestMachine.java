package com.itmecasey.barelycore.selftest;

import com.itmecasey.barelycore.api.compat.BarelyCoreEnergyStorage;
import com.itmecasey.barelycore.api.compat.BarelyCoreFluidStack;
import com.itmecasey.barelycore.api.compat.BarelyCoreFluidStorage;
import com.itmecasey.barelycore.api.compat.BarelyCoreTransfers;
import com.itmecasey.barelycore.api.registration.BarelyCoreRegistrations;
import com.itmecasey.barelycore.api.storage.BarelyCoreBattery;
import com.itmecasey.barelycore.api.storage.BarelyCoreHeld;
import com.itmecasey.barelycore.api.storage.BarelyCoreStorages;
import com.itmecasey.barelycore.api.storage.BarelyCoreTank;
import com.itmecasey.barelycore.internal.SelfTest;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;

/** A block that offers items, fluid and energy, registered only for the server self-test. */
final class SelfTestMachine extends BlockEntity {
    private static Supplier<Block> block;
    private static Supplier<BlockEntityType<SelfTestMachine>> type;
    private static Supplier<Block> customBlock;
    private static Supplier<BlockEntityType<CustomViewMachine>> customType;
    private final SimpleContainer items = new SimpleContainer(3) {
        @Override
        public int getMaxStackSize(ItemStack stack) {
            return stack.is(Items.FLINT) ? 3 : super.getMaxStackSize(stack);
        }
    };
    private final BarelyCoreTank tank = new BarelyCoreTank(4000, this::setChanged);
    private final BarelyCoreBattery battery = new BarelyCoreBattery(1000, 100, 100, this::setChanged);

    private SelfTestMachine(BlockPos pos, BlockState state) {
        super(type.get(), pos, state);
    }

    private static final class MachineBlock extends Block implements EntityBlock {
        MachineBlock(Properties properties) {
            super(properties);
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new SelfTestMachine(pos, state);
        }
    }

    private static Supplier<Item> cell;

    static void register(String modId) {
        cell = BarelyCoreRegistrations.register(modId, Registries.ITEM, "selftest_cell",
                id -> new Item(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).stacksTo(1)));
        BarelyCoreHeld.exposeEnergy(cell, 1000, 100, 100);
        BarelyCoreHeld.exposeFluid(cell, 2000);
        block = BarelyCoreRegistrations.register(modId, Registries.BLOCK, "selftest_machine",
                id -> new MachineBlock(BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, id))));
        type = BarelyCoreRegistrations.register(modId, Registries.BLOCK_ENTITY_TYPE, "selftest_machine",
                id -> com.itmecasey.barelycore.api.registration.BarelyCoreRegistrations.blockEntityType(SelfTestMachine::new, block.get()));
        BarelyCoreStorages.exposeItems(type, (machine, side) -> machine.items);
        BarelyCoreStorages.exposeFluids(type, (machine, side) -> machine.tank);
        BarelyCoreStorages.exposeEnergy(type, (machine, side) -> machine.battery);
        customBlock = BarelyCoreRegistrations.register(modId, Registries.BLOCK, "selftest_custom_machine",
                id -> new CustomViewBlock(BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, id))));
        customType = BarelyCoreRegistrations.register(modId, Registries.BLOCK_ENTITY_TYPE, "selftest_custom_machine",
                id -> BarelyCoreRegistrations.blockEntityType(CustomViewMachine::new, customBlock.get()));
        BarelyCoreStorages.exposeFluidStorage(customType, (machine, side) -> machine.open ? machine.fluidView : null);
        BarelyCoreStorages.exposeEnergyStorage(customType, (machine, side) -> machine.energyView);
    }

    private static final class CustomViewBlock extends Block implements EntityBlock {
        CustomViewBlock(Properties properties) {
            super(properties);
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new CustomViewMachine(pos, state);
        }
    }

    private static final class CustomViewMachine extends BlockEntity {
        private final BarelyCoreTank tank = new BarelyCoreTank(2000, this::setChanged);
        private final BarelyCoreBattery battery = new BarelyCoreBattery(500, 50, 50, this::setChanged);
        private boolean open = true;
        private final BarelyCoreFluidStorage fluidView = new BarelyCoreFluidStorage() {
            @Override
            public int size() {
                return tank.size();
            }

            @Override
            public BarelyCoreFluidStack getStack(int index) {
                return tank.getStack(index);
            }

            @Override
            public int insert(BarelyCoreFluidStack stack, boolean simulate) {
                return tank.insert(stack, simulate);
            }

            @Override
            public BarelyCoreFluidStack extract(int index, int amount, boolean simulate) {
                return tank.extract(index, amount, simulate);
            }
        };
        private final BarelyCoreEnergyStorage energyView = new BarelyCoreEnergyStorage() {
            @Override
            public int amount() {
                return battery.amount();
            }

            @Override
            public int capacity() {
                return battery.capacity();
            }

            @Override
            public int insert(int amount, boolean simulate) {
                return battery.insert(amount, simulate);
            }

            @Override
            public int extract(int amount, boolean simulate) {
                return battery.extract(amount, simulate);
            }
        };

        private CustomViewMachine(BlockPos pos, BlockState state) {
            super(customType.get(), pos, state);
        }
    }

    private static void held(ServerLevel level, SelfTestHooks hooks) {
        var player = hooks.fakePlayer(level);
        var before = player.getItemInHand(InteractionHand.MAIN_HAND);
        try {
            var stack = new ItemStack(cell.get());
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            var energy = BarelyCoreTransfers.energy(player, InteractionHand.MAIN_HAND);
            var fluids = BarelyCoreTransfers.fluids(player, InteractionHand.MAIN_HAND);
            SelfTest.check("api_held_energy", energy != null && energy.insert(500, false) == 100
                    && BarelyCoreHeld.energy(player.getItemInHand(InteractionHand.MAIN_HAND)) == 100
                    && energy.extract(30, false) == 30
                    && BarelyCoreHeld.energy(player.getItemInHand(InteractionHand.MAIN_HAND)) == 70);
            SelfTest.check("api_held_fluid", fluids != null
                    && fluids.insert(new BarelyCoreFluidStack(Fluids.LAVA, 5000), false) == 2000
                    && BarelyCoreHeld.fluid(player.getItemInHand(InteractionHand.MAIN_HAND)).amount() == 2000
                    && fluids.extract(0, 2000, false).amount() == 2000
                    && BarelyCoreHeld.fluid(player.getItemInHand(InteractionHand.MAIN_HAND)).isEmpty());

            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
            var bucketHeld = BarelyCoreTransfers.fluids(player, InteractionHand.MAIN_HAND);
            boolean filledBucket = bucketHeld != null
                    && bucketHeld.insert(new BarelyCoreFluidStack(Fluids.WATER, 1000), false) == 1000
                    && player.getItemInHand(InteractionHand.MAIN_HAND).is(Items.WATER_BUCKET);
            var waterHeld = BarelyCoreTransfers.fluids(player, InteractionHand.MAIN_HAND);
            boolean drainedBucket = waterHeld != null
                    && waterHeld.extract(0, 1000, false).amount() == 1000
                    && player.getItemInHand(InteractionHand.MAIN_HAND).is(Items.BUCKET);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET, 2));
            var stackedHeld = BarelyCoreTransfers.fluids(player, InteractionHand.MAIN_HAND);
            boolean stackedFilled = stackedHeld != null
                    && stackedHeld.insert(new BarelyCoreFluidStack(Fluids.WATER, 1000), false) == 1000
                    && player.getItemInHand(InteractionHand.MAIN_HAND).is(Items.BUCKET)
                    && player.getItemInHand(InteractionHand.MAIN_HAND).getCount() == 1
                    && player.getInventory().contains(new ItemStack(Items.WATER_BUCKET));
            SelfTest.check("api_held_bucket_swap", filledBucket && drainedBucket && stackedFilled);
            var emptyBucket = new ItemStack(Items.BUCKET);
            var waterBucket = new ItemStack(Items.WATER_BUCKET);
            var emptyBucketView = BarelyCoreTransfers.fluids(emptyBucket);
            var waterBucketView = BarelyCoreTransfers.fluids(waterBucket);
            var cellView = BarelyCoreTransfers.fluids(new ItemStack(cell.get()));
            SelfTest.check("api_stack_fluids", BarelyCoreTransfers.fluids(ItemStack.EMPTY) == null
                    && BarelyCoreTransfers.fluids(new ItemStack(Items.STONE)) == null
                    && emptyBucketView != null && emptyBucketView.getStack(0).isEmpty()
                    && emptyBucketView.insert(new BarelyCoreFluidStack(Fluids.WATER, 1000), true) == 1000
                    && emptyBucket.is(Items.BUCKET)
                    && waterBucketView != null && waterBucketView.getStack(0).fluid() == Fluids.WATER
                    && waterBucketView.getStack(0).amount() == 1000
                    && waterBucketView.extract(0, 1000, true).amount() == 1000
                    && waterBucket.is(Items.WATER_BUCKET)
                    && cellView != null && cellView.insert(new BarelyCoreFluidStack(Fluids.WATER, 500), true) == 500);
        } finally {
            player.getInventory().clearContent();
            player.setItemInHand(InteractionHand.MAIN_HAND, before);
        }
    }

    static void run(ServerLevel level, SelfTestHooks hooks) {
        held(level, hooks);
        var pos = new BlockPos(4, level.getSeaLevel() + 8, 0);
        var previous = level.getBlockState(pos);
        try {
            level.setBlock(pos, block.get().defaultBlockState(), Block.UPDATE_ALL);
            var machine = (SelfTestMachine) level.getBlockEntity(pos);
            var items = BarelyCoreTransfers.items(level, pos, null);
            var fluids = BarelyCoreTransfers.fluids(level, pos, null);
            var energy = BarelyCoreTransfers.energy(level, pos, null);
            SelfTest.check("api_expose_items", items != null && items.insert(new ItemStack(Items.STONE, 5), false).isEmpty()
                    && machine.items.getItem(0).getCount() == 5);
            // a slot that takes fewer of an item than a stack of it: slot 0 holds stone, so two slots of three
            SelfTest.check("api_expose_item_limit", items != null
                    && items.insert(new ItemStack(Items.FLINT, 10), false).getCount() == 4
                    && machine.items.getItem(1).getCount() == 3 && machine.items.getItem(2).getCount() == 3);
            SelfTest.check("api_expose_fluids", fluids != null
                    && fluids.insert(new BarelyCoreFluidStack(Fluids.WATER, 5000), false) == 4000
                    && machine.tank.getStack(0).amount() == 4000 && fluids.extract(0, 1000, false).amount() == 1000);
            SelfTest.check("api_expose_energy", energy != null && energy.insert(250, true) == 100
                    && energy.amount() == 0 && energy.insert(250, false) == 100 && machine.battery.amount() == 100);
            hooks.cancelled(() -> {
                fluids.extract(0, 1000, false);
                fluids.insert(new BarelyCoreFluidStack(Fluids.WATER, 500), false);
                energy.extract(40, false);
                items.extract(0, 2, false);
            });
            SelfTest.check("api_expose_rollback", machine.tank.getStack(0).amount() == 3000
                    && machine.battery.amount() == 100 && machine.items.getItem(0).getCount() == 5);
        } finally {
            level.removeBlockEntity(pos);
            level.setBlock(pos, previous, Block.UPDATE_ALL);
        }
        var customPos = new BlockPos(6, level.getSeaLevel() + 8, 0);
        var customPrevious = level.getBlockState(customPos);
        try {
            level.setBlock(customPos, customBlock.get().defaultBlockState(), Block.UPDATE_ALL);
            var machine = (CustomViewMachine) level.getBlockEntity(customPos);
            var fluids = BarelyCoreTransfers.fluids(level, customPos, null);
            var energy = BarelyCoreTransfers.energy(level, customPos, null);
            SelfTest.check("api_expose_storage_views", fluids != null && energy != null
                    && fluids.insert(new BarelyCoreFluidStack(Fluids.WATER, 500), true) == 500
                    && machine.tank.getStack(0).isEmpty()
                    && fluids.insert(new BarelyCoreFluidStack(Fluids.WATER, 500), false) == 500
                    && machine.tank.getStack(0).amount() == 500
                    && energy.insert(50, true) == 50 && machine.battery.amount() == 0
                    && energy.insert(50, false) == 50 && machine.battery.amount() == 50);
            machine.open = false;
            BarelyCoreStorages.changed(machine);
            boolean closed = BarelyCoreTransfers.fluids(level, customPos, null) == null;
            machine.open = true;
            BarelyCoreStorages.changed(machine);
            var reopened = BarelyCoreTransfers.fluids(level, customPos, null);
            SelfTest.check("api_storages_changed", closed && reopened != null && reopened.getStack(0).amount() == 500);
        } finally {
            level.removeBlockEntity(customPos);
            level.setBlock(customPos, customPrevious, Block.UPDATE_ALL);
        }
    }
}
