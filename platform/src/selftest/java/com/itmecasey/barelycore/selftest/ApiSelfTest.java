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
    private static final String MOD_ID = "barelycore";
    private final Supplier<Boolean> configured;
    private final Supplier<Integer> ranged;
    private final Supplier<Item> item;
    private final BarelyCoreFluid fluid;
    private boolean configLoaded;
    private boolean started;
    private volatile boolean commandRegistered;
    private boolean ticked;
    private Supplier<CreativeModeTab> tab;

    private final SelfTestHooks hooks;

    public ApiSelfTest(SelfTestHooks hooks) {
        this.hooks = hooks;
        var config = BarelyCoreConfigs.builder(MOD_ID, BarelyCoreConfigs.Side.LOCAL, "barelycore-selftest.toml");
        configured = config.define("fixtureEnabled", true);
        ranged = config.comment("A ranged value").push("section").define("fixtureRange", 4, 1, 8);
        config.pop().onChange(() -> configLoaded = true).register();
        item = BarelyCoreRegistrations.register(MOD_ID, Registries.ITEM, "selftest_item",
                id -> new Item(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id))));
        fluid = BarelyCoreFluids.register(MOD_ID, "selftest_fluid", 0x579C75);
        SelfTestMachine.register(MOD_ID);
        BarelyCoreEvents.serverStarted(server -> started = true);
        BarelyCoreEvents.serverTick(server -> ticked = true);
        BarelyCoreEvents.commands((dispatcher, context) -> {
            dispatcher.register(Commands.literal("barelycore_selftest"));
            commandRegistered = dispatcher.getRoot().getChild("barelycore_selftest") != null;
        });
        tab = BarelyCoreTabs.register(MOD_ID, "selftest", Component.literal("Self test"), item, output -> output.accept(item.get()));
    }

    public void run(ServerLevel level) {
        SelfTestMachine.run(level, hooks);
        blockLookup(level);
        SidedCraftingSelfTest.run(level.getServer());
        SelfTest.check("api_events", started && commandRegistered);
        SelfTest.check("api_creative_tab", tab.get().getIconItem().is(item.get()));
        SelfTest.check("api_config_loaded", configured.get() && ranged.get() == 4 && configLoaded);
        SelfTest.check("api_registration", BuiltInRegistries.ITEM.getValue(
                Identifier.fromNamespaceAndPath(MOD_ID, "selftest_item")) == item.get());
        SelfTest.check("api_mod_lookup", BarelyCoreMods.isLoaded(MOD_ID) && !BarelyCoreMods.isLoaded("not_a_mod"));
        var pos = new BlockPos(0, level.getSeaLevel() + 8, 0);
        var previous = level.getBlockState(pos);
        try {
            level.removeBlock(pos, false);
            var bucket = (BucketItem) fluid.bucket().get();
            boolean placed = bucket.emptyContents(null, level, pos, null);
            boolean sourcePlaced = level.getFluidState(pos).isSource() && level.getFluidState(pos).is(fluid.source().get());
            var picked = fluid.block().get().pickupBlock(null, level, pos, level.getBlockState(pos));
            SelfTest.check("api_bucket_place_pickup", placed && sourcePlaced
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
