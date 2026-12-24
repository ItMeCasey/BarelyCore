package com.itmecasey.barelycore.selftest;

import com.itmecasey.barelycore.api.compat.BarelyCoreFluidStack;
import com.itmecasey.barelycore.api.compat.BarelyCoreTransfers;
import com.itmecasey.barelycore.api.registration.BarelyCoreRegistrations;
import com.itmecasey.barelycore.api.storage.BarelyCoreBattery;
import com.itmecasey.barelycore.api.storage.BarelyCoreStorages;
import com.itmecasey.barelycore.api.storage.BarelyCoreTank;
import com.itmecasey.barelycore.internal.SelfTest;
import net.minecraft.core.Registry;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;

/**
 * Storage exposure on blocks built the way mods build them, registered only for the server self-test: one block with two
 * block entity types (a tall station's two halves), and a container block entity with per-side slot rules.
 */
final class SidedStorageSelfTest {
    private static Supplier<Block> sharedBlock;
    private static Supplier<BlockEntityType<Half>> lowType;
    private static Supplier<BlockEntityType<Half>> highType;
    private static Supplier<Block> containerBlock;
    private static Supplier<BlockEntityType<SidedContainer>> containerType;

    private SidedStorageSelfTest() {}

    /** Up reaches slot 0, down reaches slot 1, west would reach slot 0 (the container is not exposed there), the others nothing. */
    private static int[] slots(Direction side) {
        return side == Direction.UP || side == Direction.WEST ? new int[] {0} : side == Direction.DOWN ? new int[] {1} : new int[0];
    }

    private static final class SidedBox extends SimpleContainer implements WorldlyContainer {
        SidedBox() {
            super(2);
        }

        @Override
        public int[] getSlotsForFace(Direction side) {
            return slots(side);
        }

        @Override
        public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
            return true;
        }

        @Override
        public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
            return true;
        }
    }

    /** One half of the station: its own block entity type, its own storages. */
    private static final class Half extends BlockEntity {
        private final SidedBox box = new SidedBox();
        private final BarelyCoreTank tank = new BarelyCoreTank(1000, this::setChanged);
        private final BarelyCoreBattery battery = new BarelyCoreBattery(500, 50, 50, this::setChanged);

        private Half(Supplier<BlockEntityType<Half>> type, BlockPos pos, BlockState state) {
            super(type.get(), pos, state);
        }
    }

    private static final class SharedBlock extends Block implements EntityBlock {
        SharedBlock(Properties properties) {
            super(properties);
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new Half(lowType, pos, state);
        }
    }

    /** A container block entity, the kind Forge answers for itself with an unsided handler. */
    private static final class SidedContainer extends RandomizableContainerBlockEntity implements WorldlyContainer {
        private NonNullList<ItemStack> stacks = NonNullList.withSize(2, ItemStack.EMPTY);

        private SidedContainer(BlockPos pos, BlockState state) {
            super(containerType.get(), pos, state);
        }

        @Override
        protected NonNullList<ItemStack> getItems() {
            return stacks;
        }

        @Override
        protected void setItems(NonNullList<ItemStack> items) {
            stacks = items;
        }

        @Override
        protected Component getDefaultName() {
            return Component.literal("selftest_sided_container");
        }

        @Override
        protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
            return null;
        }

        @Override
        public int getContainerSize() {
            return 2;
        }

        @Override
        public int[] getSlotsForFace(Direction side) {
            return slots(side);
        }

        @Override
        public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
            return true;
        }

        @Override
        public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
            return true;
        }
    }

    private static final class ContainerBlock extends Block implements EntityBlock {
        ContainerBlock(Properties properties) {
            super(properties);
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new SidedContainer(pos, state);
        }
    }

    static void register(String modId) {
        sharedBlock = BarelyCoreRegistrations.register(modId, Registry.BLOCK_REGISTRY, "selftest_shared",
                id -> new SharedBlock(BlockBehaviour.Properties.of(net.minecraft.world.level.material.Material.STONE)));
        lowType = BarelyCoreRegistrations.register(modId, Registry.BLOCK_ENTITY_TYPE_REGISTRY, "selftest_shared_low",
                id -> BarelyCoreRegistrations.blockEntityType((pos, state) -> new Half(lowType, pos, state), sharedBlock.get()));
        highType = BarelyCoreRegistrations.register(modId, Registry.BLOCK_ENTITY_TYPE_REGISTRY, "selftest_shared_high",
                id -> BarelyCoreRegistrations.blockEntityType((pos, state) -> new Half(highType, pos, state), sharedBlock.get()));
        for (var type : java.util.List.of(lowType, highType)) {
            BarelyCoreStorages.exposeItems(type, (half, side) -> half.box);
            BarelyCoreStorages.exposeFluids(type, (half, side) -> half.tank);
            BarelyCoreStorages.exposeEnergy(type, (half, side) -> half.battery);
        }
        containerBlock = BarelyCoreRegistrations.register(modId, Registry.BLOCK_REGISTRY, "selftest_sided_container",
                id -> new ContainerBlock(BlockBehaviour.Properties.of(net.minecraft.world.level.material.Material.STONE)));
        containerType = BarelyCoreRegistrations.register(modId, Registry.BLOCK_ENTITY_TYPE_REGISTRY, "selftest_sided_container",
                id -> BarelyCoreRegistrations.blockEntityType(SidedContainer::new, containerBlock.get()));
        BarelyCoreStorages.exposeItems(containerType, (machine, side) -> side == Direction.WEST ? null : machine);
    }

    /** Both halves answer, each with its own storages and per-side rules. */
    private static boolean half(ServerLevel level, BlockPos pos, Half half, ItemStack up, ItemStack down) {
        var north = BarelyCoreTransfers.items(level, pos, Direction.NORTH);
        var top = BarelyCoreTransfers.items(level, pos, Direction.UP);
        var bottom = BarelyCoreTransfers.items(level, pos, Direction.DOWN);
        var fluids = BarelyCoreTransfers.fluids(level, pos, null);
        var energy = BarelyCoreTransfers.energy(level, pos, null);
        if (top == null || bottom == null || fluids == null || energy == null) return false;
        boolean blocked = north == null || north.insert(new ItemStack(Items.GOLD_INGOT, 3), false).getCount() == 3;
        return blocked
                && top.insert(up, false).isEmpty() && half.box.getItem(0).getCount() == up.getCount()
                && half.box.getItem(1).isEmpty()
                && bottom.insert(down, false).isEmpty() && half.box.getItem(1).getCount() == down.getCount()
                && fluids.insert(new BarelyCoreFluidStack(Fluids.WATER, 250), false) == 250
                && half.tank.getStack(0).amount() == 250
                && energy.insert(30, false) == 30 && half.battery.amount() == 30;
    }

    static void run(ServerLevel level) {
        var pos = new BlockPos(8, level.getSeaLevel() + 8, 0);
        var previous = level.getBlockState(pos);
        try {
            level.setBlock(pos, sharedBlock.get().defaultBlockState(), Block.UPDATE_ALL);
            var low = level.getBlockEntity(pos);
            boolean lowOk = low instanceof Half first && first.getType() == lowType.get()
                    && half(level, pos, first, new ItemStack(Items.STONE, 2), new ItemStack(Items.DIRT, 3));
            var state = level.getBlockState(pos);
            level.removeBlockEntity(pos);
            var upper = new Half(highType, pos, state);
            level.setBlockEntity(upper);
            boolean highOk = level.getBlockEntity(pos) == upper
                    && half(level, pos, upper, new ItemStack(Items.COBBLESTONE, 4), new ItemStack(Items.SAND, 5));
            SelfTest.check("api_expose_two_types_one_block", lowOk && highOk);
        } finally {
            level.removeBlockEntity(pos);
            level.setBlock(pos, previous, Block.UPDATE_ALL);
        }
        var containerPos = new BlockPos(10, level.getSeaLevel() + 8, 0);
        var containerPrevious = level.getBlockState(containerPos);
        try {
            level.setBlock(containerPos, containerBlock.get().defaultBlockState(), Block.UPDATE_ALL);
            var machine = (SidedContainer) level.getBlockEntity(containerPos);
            var north = BarelyCoreTransfers.items(level, containerPos, Direction.NORTH);
            var top = BarelyCoreTransfers.items(level, containerPos, Direction.UP);
            var bottom = BarelyCoreTransfers.items(level, containerPos, Direction.DOWN);
            boolean sidesClosed = north == null
                    || north.insert(new ItemStack(Items.GOLD_INGOT, 3), false).getCount() == 3;
            SelfTest.check("api_expose_container_sides", sidesClosed && machine.isEmpty()
                    && top != null && top.insert(new ItemStack(Items.STONE, 2), false).isEmpty()
                    && machine.getItem(0).getCount() == 2 && machine.getItem(1).isEmpty()
                    && bottom != null && bottom.insert(new ItemStack(Items.DIRT, 3), false).isEmpty()
                    && machine.getItem(0).getCount() == 2 && machine.getItem(1).getCount() == 3);
            machine.clearContent();
            var west = BarelyCoreTransfers.items(level, containerPos, Direction.WEST);
            SelfTest.check("api_expose_container_side_not_exposed", west == null
                    || west.insert(new ItemStack(Items.GOLD_INGOT, 3), false).getCount() == 3 && machine.isEmpty());
        } finally {
            level.removeBlockEntity(containerPos);
            level.setBlock(containerPos, containerPrevious, Block.UPDATE_ALL);
        }
    }
}
