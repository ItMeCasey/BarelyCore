package com.itmecasey.barelycore.fixture;

import com.itmecasey.barelycore.api.inventory.MenuTransfers;
import com.itmecasey.barelycore.api.inventory.PlayerInventorySlots;
import com.itmecasey.barelycore.api.inventory.SlotRange;
import com.itmecasey.barelycore.api.material.MaterialItems;
import com.itmecasey.barelycore.api.menu.BarelyCoreMenu;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import com.itmecasey.barelycore.api.network.BarelyCorePayloads;
import com.itmecasey.barelycore.api.registration.BarelyCoreRegistrations;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.Items;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import java.util.function.Supplier;

public final class FixtureMod {
    public static final String ID = "barelycore_fixture";
    static Supplier<Item> material;

    static BarelyCoreMenu<FixtureDataMenu, Integer> menu;
    /** Never opened: it shares its screen factory with {@link #menu}, as a mod with several machines does. */
    static BarelyCoreMenu<FixtureDataMenu, Integer> secondMenu;
    static Supplier<Item> tinIngot;
    static Supplier<Block> tinBlock;

    private FixtureMod() {}

    /** Called by each loader's entry point. */
    public static void init(boolean client, java.nio.file.Path configDir) {
        FixtureNative.instance = new FixtureNative(configDir);
        tinIngot = BarelyCoreRegistrations.register(ID, Registries.ITEM, GenerateAssets.TIN_INGOT.id(),
                id -> MaterialItems.create(GenerateAssets.TIN_INGOT));
        tinBlock = BarelyCoreRegistrations.register(ID, Registries.BLOCK, GenerateAssets.TIN_BLOCK.id(),
                id -> new Block(BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, id))));
        BarelyCoreRegistrations.register(ID, Registries.ITEM, GenerateAssets.TIN_BLOCK.id(), id -> new BlockItem(
                tinBlock.get(), new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).useBlockDescriptionPrefix()));
        menu = BarelyCoreMenu.register(ID, "data", ByteBufCodecs.VAR_INT,
                (containerId, inventory, value) -> new FixtureDataMenu(containerId, value));
        secondMenu = BarelyCoreMenu.register(ID, "data_second", ByteBufCodecs.VAR_INT,
                (containerId, inventory, value) -> new FixtureDataMenu(containerId, value));
        if (client) FixtureClientSetup.register();
        BarelyCorePayloads.protocolVersion(ID, "2");
        BarelyCorePayloads.optionalPlayToClient(Ping.TYPE, Ping.CODEC, (payload, player) -> FixtureState.tracked = true);
        material = BarelyCoreRegistrations.register(ID, Registries.ITEM, GenerateAssets.ITEM.id(),
                id -> MaterialItems.create(GenerateAssets.ITEM));
        BarelyCorePayloads.playToServer(Request.TYPE, Request.CODEC, (payload, player) -> {
            BarelyCorePayloads.sendToPlayer(player, new Reply(payload.nonce(), testQuickMove(player),
                    testRecipeBook(player), testCraftRemainder(player), testMaterialData(player),
                    FixtureNative.instance.place(player)));
            BarelyCorePayloads.sendToTracking(player.level(), player.blockPosition(), new Ping(payload.nonce()));
            menu.open(player, Component.literal("Fixture"), 77, (containerId, inventory, opener) ->
                    new FixtureDataMenu(containerId, 77));
        });
        BarelyCorePayloads.playToClient(Reply.TYPE, Reply.CODEC, (payload, player) -> FixtureState.reply = payload);
    }

    private static boolean testMaterialData(ServerPlayer player) {
        var level = player.level();
        var manager = level.getServer().getRecipeManager();
        boolean recipes = List.of("tin_block", "tin_ingot_from_block").stream().allMatch(path -> manager.byKey(
                ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath(ID, path))).isPresent());
        boolean drops = Block.getDrops(tinBlock.get().defaultBlockState(), level, player.blockPosition(), null, null, ItemStack.EMPTY).stream()
                .anyMatch(stack -> stack.is(tinBlock.get().asItem()));
        boolean tagged = new ItemStack(tinIngot.get()).is(TagKey.create(Registries.ITEM,
                Identifier.fromNamespaceAndPath("c", "ingots/tin")));
        return recipes && drops && tagged;
    }

    private static boolean testQuickMove(ServerPlayer player) {
        var menu = new TransferMenu();
        menu.slots.getFirst().set(new ItemStack(material.get(), 3));
        ItemStack moved = menu.quickMoveStack(player, 0);
        var back = menu.quickMoveStack(player, 36);
        return moved.is(material.get()) && moved.getCount() == 3 && back.getCount() == 3
                && menu.getSlot(0).getItem().getCount() == 3 && menu.getSlot(36).getItem().isEmpty();
    }

    private static boolean testRecipeBook(ServerPlayer player) {
        var level = player.level();
        var inventory = player.getInventory();
        var manager = level.getServer().getRecipeManager();
        var id = ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath("barelycore", "selftest_sided_left"));
        var recipe = manager.byKey(id).orElseThrow();
        var old = inventory.getItem(0).copy();
        var table = new CraftingMenu(99, inventory, ContainerLevelAccess.create(level, player.blockPosition()));
        try {
            inventory.setItem(0, new ItemStack(Items.ECHO_SHARD, 2));
            player.inventoryMenu.handlePlacement(false, false, recipe, level, inventory);
            var grid = player.inventoryMenu.getInputGridSlots();
            boolean small = player.inventoryMenu.getResultSlot().getItem().is(Items.IRON_INGOT)
                    && grid.get(0).getItem().isEmpty() && grid.get(1).getItem().is(Items.ECHO_SHARD)
                    && grid.get(2).getItem().is(Items.ECHO_SHARD) && grid.get(3).getItem().isEmpty();
            for (var slot : grid) slot.set(ItemStack.EMPTY);
            inventory.setItem(0, new ItemStack(Items.ECHO_SHARD, 2));
            table.handlePlacement(false, false, recipe, level, inventory);
            return small && table.getResultSlot().getItem().is(Items.IRON_INGOT);
        } finally {
            for (var slot : player.inventoryMenu.getInputGridSlots()) slot.set(ItemStack.EMPTY);
            for (var slot : table.getInputGridSlots()) slot.set(ItemStack.EMPTY);
            inventory.setItem(0, old);
        }
    }

    private static boolean testCraftRemainder(ServerPlayer player) {
        var level = player.level();
        var menu = new CraftingMenu(100, player.getInventory(), ContainerLevelAccess.create(level, player.blockPosition()));
        var slots = menu.getInputGridSlots();
        try {
            slots.get(0).set(new ItemStack(Items.WATER_BUCKET));
            slots.get(4).set(new ItemStack(Items.ECHO_SHARD));
            if (!menu.getResultSlot().getItem().is(Items.GOLD_NUGGET)) return false;
            menu.clicked(0, 0, ContainerInput.PICKUP, player);
            return menu.getCarried().is(Items.GOLD_NUGGET) && menu.getCarried().getCount() == 2
                    && slots.get(0).getItem().is(Items.BUCKET) && slots.get(4).getItem().isEmpty();
        } finally {
            menu.setCarried(ItemStack.EMPTY);
            for (var slot : slots) slot.set(ItemStack.EMPTY);
        }
    }

    private static final class TransferMenu extends AbstractContainerMenu {
        private static final SlotRange MACHINE = new SlotRange(0, 1);
        private static final PlayerInventorySlots PLAYER = new PlayerInventorySlots(new SlotRange(1, 28), new SlotRange(28, 37));

        private TransferMenu() {
            super(null, 0);
            var machine = new SimpleContainer(1);
            var inventory = new SimpleContainer(36);
            addSlot(FixtureCompat.slot(machine, 0));
            for (int index = 0; index < 36; index++) addSlot(FixtureCompat.slot(inventory, index));
        }

        @Override
        public boolean stillValid(Player player) {
            return true;
        }

        @Override
        public ItemStack quickMoveStack(Player player, int index) {
            var slot = getSlot(index);
            var stack = slot.getItem();
            if (stack.isEmpty()) return ItemStack.EMPTY;
            var original = stack.copy();
            if (!MenuTransfers.moveBetweenMachineAndPlayer(this::moveItemStackTo, stack, MACHINE, PLAYER, index)) {
                return ItemStack.EMPTY;
            }
            if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
            else slot.setChanged();
            return original;
        }
    }

    record Ping(int nonce) implements CustomPacketPayload {
        static final Type<Ping> TYPE = new Type<>(Identifier.fromNamespaceAndPath(ID, "ping"));
        static final StreamCodec<RegistryFriendlyByteBuf, Ping> CODEC =
                StreamCodec.composite(ByteBufCodecs.VAR_INT, Ping::nonce, Ping::new);
        public Type<Ping> type() { return TYPE; }
    }

    record Request(int nonce) implements CustomPacketPayload {
        static final Type<Request> TYPE = new Type<>(Identifier.fromNamespaceAndPath(ID, "request"));
        static final StreamCodec<RegistryFriendlyByteBuf, Request> CODEC =
                StreamCodec.composite(ByteBufCodecs.VAR_INT, Request::nonce, Request::new);
        public Type<Request> type() { return TYPE; }
    }

    record Reply(int nonce, boolean quickMovePassed, boolean recipeBookPassed, boolean remainderPassed, boolean materialPassed, BlockPos fluidPos) implements CustomPacketPayload {
        static final Type<Reply> TYPE = new Type<>(Identifier.fromNamespaceAndPath(ID, "reply"));
        static final StreamCodec<RegistryFriendlyByteBuf, Reply> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Reply::nonce, ByteBufCodecs.BOOL, Reply::quickMovePassed,
                ByteBufCodecs.BOOL, Reply::recipeBookPassed,
                ByteBufCodecs.BOOL, Reply::remainderPassed, ByteBufCodecs.BOOL, Reply::materialPassed, BlockPos.STREAM_CODEC, Reply::fluidPos, Reply::new);
        public Type<Reply> type() { return TYPE; }
    }
}
