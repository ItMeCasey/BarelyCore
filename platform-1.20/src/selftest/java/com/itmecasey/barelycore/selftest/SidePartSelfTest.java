package com.itmecasey.barelycore.selftest;

import com.itmecasey.barelycore.api.compat.BarelyCoreTransfers;
import com.itmecasey.barelycore.api.event.BarelyCoreEvents;
import com.itmecasey.barelycore.api.look.BlockLook;
import com.itmecasey.barelycore.api.look.LookBlockEntity;
import com.itmecasey.barelycore.api.pipe.NetworkPipe;
import com.itmecasey.barelycore.api.pipe.PipeBox;
import com.itmecasey.barelycore.api.pipe.PipeNetworks;
import com.itmecasey.barelycore.api.pipe.SidePart;
import com.itmecasey.barelycore.api.pipe.SidePartHost;
import com.itmecasey.barelycore.api.pipe.SidePartItem;
import com.itmecasey.barelycore.api.pipe.SidePartType;
import com.itmecasey.barelycore.api.pipe.SideParts;
import com.itmecasey.barelycore.api.registration.BarelyCoreRegistrations;
import com.itmecasey.barelycore.internal.Ids;
import com.itmecasey.barelycore.internal.SelfTest;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** A pipe with parts on its sides: placing, saving, syncing, item lookup, breaking and networks. */
final class SidePartSelfTest {
    private static final ResourceLocation NETWORK = Ids.of("barelycore", "selftest_network");
    private static Supplier<Block> block;
    private static Supplier<BlockEntityType<Pipe>> type;
    private static Supplier<Item> item;
    private static SidePartType partType;
    private static int chunks;
    private static final List<BlockPos> CHANGED = new ArrayList<>();

    private SidePartSelfTest() {
    }

    private static final class PipeBlock extends Block implements EntityBlock {
        PipeBlock(Properties properties) {
            super(properties);
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new Pipe(pos, state);
        }
    }

    private static final class Pipe extends LookBlockEntity implements SidePartHost {
        private final SideParts parts = new SideParts(this);

        private Pipe(BlockPos pos, BlockState state) {
            super(type.get(), pos, state);
        }

        @Override
        public BlockLook look() {
            return new BlockLook(parts.look());
        }

        @Override
        public SideParts parts() {
            return parts;
        }

        @Override
        public void partsChanged() {
            lookChanged();
        }

        @Override
        public boolean carries(ResourceLocation network) {
            return network.equals(NETWORK);
        }

        @Override
        public boolean joins(ResourceLocation network, Direction side) {
            return carries(network) && !parts.occupied(side);
        }

        @Override
        protected void saveAdditional(CompoundTag output, HolderLookup.Provider registries) {
            super.saveAdditional(output, registries);
            CompoundTag saved = new CompoundTag();
            parts.save(saved, registries);
            output.put("parts", saved);
        }

        @Override
        protected void loadAdditional(CompoundTag input, HolderLookup.Provider registries) {
            super.loadAdditional(input, registries);
            parts.load(input.getCompound("parts"), registries);
        }

        /** Only what is drawn; nothing at all when there is nothing to draw. */
        @Override
        protected void saveForClients(CompoundTag output, HolderLookup.Provider registries) {
            parts.saveLook(output, registries);
        }
    }

    private static final class Box extends SidePart {
        private final SimpleContainer items = new SimpleContainer(1);
        private int color;
        private int attached;

        @Override
        public List<BlockLook.Piece> look() {
            return List.of(BlockLook.Model.fromBottom(Ids.of("barelycore", "block/look"), side()).moved(color, 0, 0));
        }

        @Override
        public List<PipeBox> boxes() {
            return List.of(new PipeBox(4, 0, 4, 12, 2, 12));
        }

        @Override
        public Container container() {
            return items;
        }

        @Override
        public void attached() {
            attached++;
        }

        @Override
        public void contents(Consumer<ItemStack> into) {
            into.accept(items.removeItemNoUpdate(0));
        }

        @Override
        public void save(CompoundTag output, HolderLookup.Provider registries) {
            output.putInt("color", color);
            output.putInt("stones", items.getItem(0).getCount());
        }

        @Override
        public void load(CompoundTag input, HolderLookup.Provider registries) {
            color = input.getInt("color");
            items.setItem(0, new ItemStack(Items.STONE, input.getInt("stones")));
        }

        @Override
        public void saveLook(CompoundTag output, HolderLookup.Provider registries) {
            output.putInt("color", color);
        }

        @Override
        public void loadLook(CompoundTag input, HolderLookup.Provider registries) {
            color = input.getInt("color");
        }
    }

    static void register(String modId) {
        block = BarelyCoreRegistrations.register(modId, Registries.BLOCK, "selftest_pipe",
                id -> new PipeBlock(BlockBehaviour.Properties.of()));
        type = BarelyCoreRegistrations.register(modId, Registries.BLOCK_ENTITY_TYPE, "selftest_pipe",
                id -> BarelyCoreRegistrations.blockEntityType(Pipe::new, block.get()));
        partType = SidePartType.register(Ids.of(modId, "selftest_part"), NETWORK, () -> item.get(), Box::new);
        item = BarelyCoreRegistrations.register(modId, Registries.ITEM, "selftest_part",
                id -> new SidePartItem(() -> partType, new Item.Properties()));
        SideParts.exposeItems(type);
        BarelyCoreEvents.chunkLoaded((level, chunk) -> chunks++);
        PipeNetworks.provide(NETWORK, new PipeNetworks.Provider() {
            @Override
            public boolean joins(Level level, BlockPos pos, Direction side) {
                return level.getBlockState(pos).is(Blocks.CHEST) && side == Direction.UP;
            }

            @Override
            public PipeNetworks.Items items(Level level, BlockPos pos) {
                return new NoItems();
            }

            @Override
            public void changed(Level level, BlockPos pos) {
                CHANGED.add(pos);
            }
        });
    }

    private record NoItems() implements PipeNetworks.Items {
        @Override
        public boolean online() {
            return false;
        }

        @Override
        public ItemStack peek(Predicate<ResourceLocation> wanted, int max) {
            return ItemStack.EMPTY;
        }

        @Override
        public ItemStack extract(ItemStack wanted) {
            return ItemStack.EMPTY;
        }

        @Override
        public ItemStack insert(ItemStack stack, boolean simulate) {
            return stack;
        }

        @Override
        public boolean same(PipeNetworks.Items other) {
            return other instanceof NoItems;
        }
    }

    static void run(ServerLevel level, SelfTestHooks hooks) {
        SelfTest.check("api_chunk_loaded", chunks > 0);
        BlockPos pos = new BlockPos(6, level.getSeaLevel() + 8, 4);
        BlockState previous = level.getBlockState(pos);
        try {
            level.setBlock(pos, block.get().defaultBlockState(), Block.UPDATE_ALL);
            check(level, pos, (Pipe) level.getBlockEntity(pos), hooks);
        } finally {
            level.setBlock(pos, previous, Block.UPDATE_ALL);
        }
    }

    private static void check(ServerLevel level, BlockPos pos, Pipe pipe, SelfTestHooks hooks) {
        var player = hooks.fakePlayer(level);
        var registries = level.registryAccess();
        boolean creative = player.getAbilities().instabuild;
        player.getAbilities().instabuild = false;
        SelfTest.check("look_empty_update", !ofClients(pipe).isEmpty() && pipe.look().equals(BlockLook.EMPTY));

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item.get(), 2));
        var hit = new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.5, 0), Direction.UP, pos, false);
        boolean placed = player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit)).consumesAction();
        boolean again = player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit)).consumesAction();
        SelfTest.check("side_part_place", placed && !again && pipe.parts().get(Direction.UP) instanceof Box box
                && box.attached == 1 && box.side() == Direction.UP && box.host() == pipe && player.getMainHandItem().getCount() == 1);
        if (!(pipe.parts().get(Direction.UP) instanceof Box part)) {
            return;
        }
        part.color = 3;

        var top = BarelyCoreTransfers.items(level, pos, Direction.UP);
        SelfTest.check("side_part_items", top != null && top.insert(new ItemStack(Items.STONE, 5), false).isEmpty()
                && part.items.getItem(0).getCount() == 5 && BarelyCoreTransfers.items(level, pos, Direction.NORTH) == null);

        SelfTest.check("side_part_at", pipe.parts().at(Vec3.atLowerCornerOf(pos).add(0.5, 1, 0.5)) == part
                && pipe.parts().at(Vec3.atLowerCornerOf(pos).add(0.5, 0, 0.5)) == null
                && pipe.parts().boxes().equals(List.of(new PipeBox(4, 14, 4, 12, 16, 12))));

        CompoundTag saved = new CompoundTag();
        pipe.parts().save(saved, registries);
        CompoundTag foreign = new CompoundTag();
        foreign.putString("id", "missingmod:part");
        foreign.putInt("kept", 7);
        saved.put("north", foreign);
        Pipe copy = new Pipe(pos, block.get().defaultBlockState());
        copy.parts().load(saved, registries);
        CompoundTag second = new CompoundTag();
        copy.parts().save(second, registries);
        SelfTest.check("side_part_save", second.equals(saved) && copy.parts().occupied(Direction.NORTH)
                && copy.parts().get(Direction.NORTH) == null && copy.parts().get(Direction.UP) instanceof Box read
                && read.color == 3 && read.items.getItem(0).getCount() == 5);

        CompoundTag sent = ofClients(pipe);
        Pipe client = new Pipe(pos, block.get().defaultBlockState());
        client.parts().loadLook(sent, registries);
        SelfTest.check("side_part_sync", client.look().equals(pipe.look()) && !sent.toString().contains("stones"));

        SelfTest.check("pipe_networks", PipeNetworks.provided(NETWORK) && !PipeNetworks.provided(NetworkPipe.STORAGE)
                && !PipeNetworks.joins(NETWORK, level, pos, Direction.UP) && PipeNetworks.joins(NETWORK, level, pos, Direction.DOWN)
                && PipeNetworks.items(NETWORK, level, pos) != null && PipeNetworks.items(NetworkPipe.STORAGE, level, pos) == null);
        PipeNetworks.changed(NETWORK, level, pos);
        SelfTest.check("pipe_networks_changed", CHANGED.equals(List.of(pos)));

        // Looks straight down at the part from above, within reach.
        player.moveTo(pos.getX() + 0.5, pos.getY() + 1.5, pos.getZ() + 0.5, 0, 90);
        player.xRotO = 90;
        player.yRotO = 0;
        AABB around = new AABB(pos).inflate(3);
        boolean looked = pipe.parts().lookedAt(player) == part;
        player.gameMode.destroyBlock(pos);
        int stones = 0;
        int parts = 0;
        for (ItemEntity drop : level.getEntitiesOfClass(ItemEntity.class, around)) {
            stones += drop.getItem().is(Items.STONE) ? drop.getItem().getCount() : 0;
            parts += drop.getItem().is(item.get()) ? drop.getItem().getCount() : 0;
            drop.discard();
        }
        SelfTest.check("side_part_break", looked && level.getBlockEntity(pos) == pipe && pipe.parts().isEmpty()
                && part.removed() && stones == 5 && parts == 1);
        player.gameMode.destroyBlock(pos);
        SelfTest.check("side_part_break_pipe", level.getBlockState(pos).isAir());
        level.getEntitiesOfClass(ItemEntity.class, around).forEach(ItemEntity::discard);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.getAbilities().instabuild = creative;
    }

    private static CompoundTag ofClients(Pipe pipe) {
        return ((net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket) pipe.getUpdatePacket()).getTag();
    }
}
