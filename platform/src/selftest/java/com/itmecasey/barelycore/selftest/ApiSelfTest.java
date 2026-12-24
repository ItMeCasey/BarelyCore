package com.itmecasey.barelycore.selftest;

import com.itmecasey.barelycore.api.compat.BarelyCoreMods;
import com.itmecasey.barelycore.api.compat.BarelyCoreTransfers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import com.itmecasey.barelycore.api.event.BarelyCoreEvents;
import com.itmecasey.barelycore.api.registration.BarelyCoreTabs;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import com.itmecasey.barelycore.api.config.BarelyCoreConfigs;
import com.itmecasey.barelycore.api.fluid.BarelyCoreFluid;
import com.itmecasey.barelycore.api.fluid.BarelyCoreFluids;
import com.itmecasey.barelycore.api.registration.BarelyCoreRegistrations;
import com.itmecasey.barelycore.internal.SelfTest;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/** Exercises the BarelyCore API on whichever loader is running; built only when the self-test property is present. */
public final class ApiSelfTest {
    private enum SelfMode { ALPHA, BETA }

    private static final String MOD_ID = "barelycore";
    private final Supplier<Boolean> configured;
    private final Supplier<Integer> ranged;
    private final Supplier<SelfMode> mode;
    private final Supplier<Double> scale;
    private final Supplier<String> label;
    private final Supplier<java.util.List<String>> names;
    private final Supplier<Item> item;
    private final BarelyCoreFluid fluid;
    private boolean configLoaded;
    private boolean started;
    private volatile boolean commandRegistered;
    private boolean ticked;
    private Supplier<CreativeModeTab> tab;

    private boolean denyBreak;
    private boolean denyLate;
    private int lateRuns;
    private int crafted;
    private int pickedUp;
    private int earned;

    private final SelfTestHooks hooks;

    public ApiSelfTest(SelfTestHooks hooks) {
        this.hooks = hooks;
        var config = BarelyCoreConfigs.builder(MOD_ID, BarelyCoreConfigs.Side.LOCAL, "barelycore-selftest.toml");
        configured = config.define("fixtureEnabled", true);
        ranged = config.push("section").comment("A ranged value").define("fixtureRange", 4, 1, 8);
        mode = config.translation("barelycore.config.fixture_mode").define("fixtureMode", SelfMode.BETA);
        scale = config.define("fixtureScale", 1.5, 0.5, 4.0);
        label = config.define("fixtureLabel", "core", text -> !text.isBlank());
        names = config.define("fixtureNames", java.util.List.of("one", "two"));
        config.pop().onChange(() -> configLoaded = true).register();
        item = BarelyCoreRegistrations.register(MOD_ID, Registries.ITEM, "selftest_item",
                id -> new Item(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id))));
        fluid = BarelyCoreFluids.register(MOD_ID, "selftest_fluid", 0x579C75);
        SelfTestMachine.register(MOD_ID);
        SidedStorageSelfTest.register(MOD_ID);
        BarelyCoreEvents.serverStarted(server -> started = true);
        com.itmecasey.barelycore.api.flora.BarelyCoreFlora.flammable(() -> Blocks.SPONGE, 30, 60);
        com.itmecasey.barelycore.api.flora.BarelyCoreFlora.compostable(item, 1.0F);
        BarelyCoreEvents.serverTick(server -> ticked = true);
        BarelyCoreEvents.blockBreak((level, player, pos, state) -> denyBreak);
        BarelyCoreEvents.blockBreakLate((level, player, pos, state) -> {
            lateRuns++;
            return denyLate;
        });
        BarelyCoreEvents.itemPickedUp((player, stack) -> pickedUp += stack.is(Items.OAK_LOG) ? stack.getCount() : 0);
        BarelyCoreEvents.itemCrafted((player, stack) -> crafted += stack.is(Items.OAK_PLANKS) ? stack.getCount() : 0);
        BarelyCoreEvents.advancementEarned((player, id) -> earned += id.toString().equals("minecraft:story/root") ? 1 : 0);
        BarelyCoreEvents.commands((dispatcher, context) -> {
            dispatcher.register(Commands.literal("barelycore_selftest"));
            commandRegistered = dispatcher.getRoot().getChild("barelycore_selftest") != null;
        });
        tab = BarelyCoreTabs.register(MOD_ID, "selftest", Component.literal("Self test"), item, output -> output.accept(item.get()));
    }

    /** The values above as the config screen lists them, and changing them through the entries. */
    private void configEntries() {
        var entries = BarelyCoreConfigs.entries(MOD_ID);
        boolean listed = entries.size() == 6
                && entries.get(5).kind() == com.itmecasey.barelycore.api.config.ConfigEntry.Kind.LIST && entries.get(0).path().isEmpty()
                && entries.get(1).path().equals(java.util.List.of("section"))
                && "A ranged value".equals(entries.get(1).comment())
                && entries.get(1).kind() == com.itmecasey.barelycore.api.config.ConfigEntry.Kind.INT
                && entries.get(1).max().intValue() == 8
                && "barelycore.config.fixture_mode".equals(entries.get(2).translationKey())
                && entries.get(2).options().equals(java.util.List.of("ALPHA", "BETA"))
                && entries.get(3).kind() == com.itmecasey.barelycore.api.config.ConfigEntry.Kind.DOUBLE
                && entries.get(4).kind() == com.itmecasey.barelycore.api.config.ConfigEntry.Kind.STRING
                && entries.stream().allMatch(com.itmecasey.barelycore.api.config.ConfigEntry::editable);
        SelfTest.check("api_config_entries", listed);
        boolean wrote = false;
        if (listed) {
            wrote = applies(entries.get(0), false, () -> !configured.get())
                    && applies(entries.get(1), 6, () -> ranged.get() == 6 && entries.get(1).value().equals(6))
                    && applies(entries.get(2), "ALPHA", () -> mode.get() == SelfMode.ALPHA)
                    && applies(entries.get(3), 2.5, () -> scale.get() == 2.5)
                    && applies(entries.get(4), "changed", () -> label.get().equals("changed"))
                    && applies(entries.get(5), java.util.List.of("a, b", "c"), () -> names.get().equals(java.util.List.of("a, b", "c")))
                    && applies(entries.get(5), java.util.List.of(), () -> names.get().isEmpty())
                    && !entries.get(1).accepts(9) && !entries.get(4).accepts(" ");
            wrote &= applies(entries.get(0), true, configured::get)
                    && applies(entries.get(1), 4, () -> ranged.get() == 4)
                    && applies(entries.get(2), SelfMode.BETA, () -> mode.get() == SelfMode.BETA)
                    && applies(entries.get(3), 1.5, () -> scale.get() == 1.5)
                    && applies(entries.get(4), "core", () -> label.get().equals("core"))
                    && applies(entries.get(5), java.util.List.of("one", "two"), () -> names.get().equals(java.util.List.of("one", "two")));
        }
        SelfTest.check("api_config_entries_write", wrote);
    }

    /**
     * Sets an entry and waits for the value to show. A loader's file watcher can reload the file between a set and the
     * save and bring the old value back, so a few tries are allowed.
     */
    private static boolean applies(com.itmecasey.barelycore.api.config.ConfigEntry entry, Object value,
            java.util.function.BooleanSupplier shown) {
        for (int attempt = 0; attempt < 5; attempt++) {
            entry.set(value);
            try {
                Thread.sleep(300);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                return false;
            }
            if (shown.getAsBoolean()) return true;
        }
        return false;
    }

    /** Asking changes nothing and runs no late listener; a late listener can stop a break, but never sees a cancelled one. */
    private void breaking(ServerLevel level) {
        var player = hooks.fakePlayer(level);
        var pos = new net.minecraft.core.BlockPos(8, 100, 8);
        var stone = net.minecraft.world.level.block.Blocks.STONE;
        level.setBlockAndUpdate(pos, stone.defaultBlockState());
        denyBreak = true;
        boolean denied = !com.itmecasey.barelycore.api.event.BarelyCorePermissions.mayBreak(player, pos);
        denyBreak = false;
        boolean allowed = com.itmecasey.barelycore.api.event.BarelyCorePermissions.mayBreak(player, pos)
                && com.itmecasey.barelycore.api.event.BarelyCorePermissions.mayPlace(player, pos)
                && com.itmecasey.barelycore.api.event.BarelyCorePermissions.mayUse(player, pos);
        SelfTest.check("api_permissions", denied && allowed && lateRuns == 0 && level.getBlockState(pos).is(stone));
        denyLate = true;
        player.gameMode.destroyBlock(pos);
        boolean stopped = lateRuns == 1 && level.getBlockState(pos).is(stone);
        denyBreak = true;
        player.gameMode.destroyBlock(pos);
        boolean skipped = lateRuns == 1 && level.getBlockState(pos).is(stone);
        denyBreak = false;
        denyLate = false;
        player.gameMode.destroyBlock(pos);
        SelfTest.check("api_block_break_late", stopped && skipped && lateRuns == 2 && level.getBlockState(pos).isAir());
    }

    /** Taking a crafting result and finishing an advancement each reach the listeners once. */
    private void progress(ServerLevel level) {
        var player = hooks.fakePlayer(level);
        var menu = player.inventoryMenu;
        menu.getSlot(1).set(new ItemStack(Items.OAK_LOG));
        menu.getSlot(0).set(new ItemStack(Items.OAK_PLANKS, 4));
        var slot = menu.getSlot(0);
        slot.onTake(player, slot.remove(4));
        SelfTest.check("api_item_crafted", crafted == 4);
        // All five fit, and count once.
        var inventory = player.getInventory();
        for (int i = 0; i < 36; i++) {
            inventory.setItem(i, new ItemStack(Items.STONE, 64));
        }
        inventory.setItem(4, new ItemStack(Items.OAK_LOG, 59));
        var dropped = new net.minecraft.world.entity.item.ItemEntity(level, 8, 100, 8, new ItemStack(Items.OAK_LOG, 5));
        dropped.setNoPickUpDelay();
        // A creative player would void what does not fit.
        boolean creative = player.getAbilities().instabuild;
        player.getAbilities().instabuild = false;
        dropped.playerTouch(player);
        player.getAbilities().instabuild = creative;
        if (pickedUp != 5) {
            org.slf4j.LoggerFactory.getLogger("barelycore").warn("Picked up {}, left {}", pickedUp, dropped.getItem());
        }
        SelfTest.check("api_item_picked_up", pickedUp == 5 && inventory.getItem(4).getCount() == 64);
        inventory.clearContent();
        var advancement = level.getServer().getAdvancements().get(Identifier.withDefaultNamespace("story/root"));
        // Fake players cannot earn advancements, so this one is an ordinary player that never joined.
        var server = level.getServer();
        var earner = new net.minecraft.server.level.ServerPlayer(server, level, new com.mojang.authlib.GameProfile(
                java.util.UUID.nameUUIDFromBytes("barelycore-advancement".getBytes()), "BarelyCoreAdv"), net.minecraft.server.level.ClientInformation.createDefault());
        var progress = new net.minecraft.server.PlayerAdvancements(server.getFixerUpper(), server.getPlayerList(),
                server.getAdvancements(), java.nio.file.Path.of("selftest-advancements.json"), earner);
        for (int i = 0; i < 2; i++) {
            advancement.value().criteria().keySet().forEach(criterion -> progress.award(advancement, criterion));
        }
        SelfTest.check("api_advancement", earned == 1);
    }

    private boolean composts(ServerLevel level) {
        var pos = new BlockPos(0, level.getSeaLevel() + 12, 0);
        var before = level.getBlockState(pos);
        var empty = net.minecraft.world.level.block.Blocks.COMPOSTER.defaultBlockState();
        level.setBlockAndUpdate(pos, empty);
        var after = net.minecraft.world.level.block.ComposterBlock.insertItem(null, empty, level, new ItemStack(item.get()), pos);
        level.setBlockAndUpdate(pos, before);
        return after.getValue(net.minecraft.world.level.block.ComposterBlock.LEVEL) == 1;
    }

    /** Fire in the air stays only beside a block that burns. */
    private static boolean burns(ServerLevel level, Block block) {
        var pos = new BlockPos(0, 300, 0); // above any hill: fire also stays on solid ground
        var before = level.getBlockState(pos);
        level.setBlockAndUpdate(pos, block.defaultBlockState());
        boolean burns = Blocks.FIRE.defaultBlockState().canSurvive(level, pos.north());
        level.setBlockAndUpdate(pos, before);
        return burns;
    }

    @SuppressWarnings("deprecation") // Forge's replacement does not exist on Fabric, and this class is shared
    public void run(ServerLevel level) {
        breaking(level);
        progress(level);
        SelfTestMachine.run(level, hooks);
        SidedStorageSelfTest.run(level);
        blockLookup(level);
        SidedCraftingSelfTest.run(level.getServer());
        SelfTest.check("api_events", started && commandRegistered);
        SelfTest.check("api_creative_tab", tab.get().getIconItem().is(item.get()));
        SelfTest.check("api_config_loaded", configured.get() && ranged.get() == 4 && configLoaded);
        configEntries();
        SelfTest.check("api_registration", BuiltInRegistries.ITEM.getValue(
                Identifier.fromNamespaceAndPath(MOD_ID, "selftest_item")) == item.get());
        SelfTest.check("api_compostable", composts(level));
        SelfTest.check("api_flammable", burns(level, Blocks.SPONGE) && !burns(level, Blocks.STONE));
        SelfTest.check("api_mod_lookup", BarelyCoreMods.isLoaded(MOD_ID) && !BarelyCoreMods.isLoaded("not_a_mod"));
        var pos = new BlockPos(0, level.getSeaLevel() + 8, 0);
        var previous = level.getBlockState(pos);
        try {
            level.removeBlock(pos, false);
            var bucket = (BucketItem) fluid.bucket().get();
            var customBucketView = BarelyCoreTransfers.fluids(new ItemStack(bucket));
            boolean customBucketReadable = customBucketView != null
                    && customBucketView.getStack(0).fluid() == fluid.source().get()
                    && customBucketView.getStack(0).amount() == 1000;
            boolean placed = bucket.emptyContents(null, level, pos, null);
            boolean sourcePlaced = level.getFluidState(pos).isSource() && level.getFluidState(pos).is(fluid.source().get());
            var picked = fluid.block().get().pickupBlock(null, level, pos, level.getBlockState(pos));
            SelfTest.check("api_bucket_place_pickup", customBucketReadable && placed && sourcePlaced
                    && picked.is(bucket) && level.getFluidState(pos).isEmpty()
                    && !com.itmecasey.barelycore.internal.compat.FluidCompat.flowing(fluid.flowing().get()).isSource());
        } finally {
            level.setBlock(pos, previous, Block.UPDATE_ALL);
        }
    }

    private static void blockLookup(ServerLevel level) {
        var pos = new BlockPos(2, level.getSeaLevel() + 8, 0);
        var previous = level.getBlockState(pos);
        try {
            level.setBlock(pos, Blocks.CHEST.defaultBlockState(), Block.UPDATE_ALL);
            var chest = BarelyCoreTransfers.items(level, pos, null);
            SelfTest.check("api_block_storage_lookup", chest != null && chest.size() == 27
                    && chest.insert(new ItemStack(Items.STONE, 4), false).isEmpty()
                    && chest.extract(0, 4, false).getCount() == 4
                    && BarelyCoreTransfers.fluids(level, pos, null) == null);
        } finally {
            level.setBlock(pos, previous, Block.UPDATE_ALL);
        }
    }
}
