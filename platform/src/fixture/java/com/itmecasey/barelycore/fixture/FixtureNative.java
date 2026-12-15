package com.itmecasey.barelycore.fixture;

import com.itmecasey.barelycore.api.config.BarelyCoreConfigs;
import com.itmecasey.barelycore.api.fluid.BarelyCoreFluid;
import com.itmecasey.barelycore.api.fluid.BarelyCoreFluids;
import java.nio.file.Path;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.level.block.Block;

/** The fixture's config and fluid, made only through the BarelyCore API. */
final class FixtureNative {
    static final int TINT = 0x579C75;
    private static final String CONFIG = "barelycore-fixture.toml";
    static FixtureNative instance;
    final Path configFile;
    volatile boolean reloaded;
    final BarelyCoreFluid fluid;

    FixtureNative(Path configDir) {
        configFile = configDir.resolve(CONFIG);
        var config = BarelyCoreConfigs.builder(FixtureMod.ID, BarelyCoreConfigs.Side.LOCAL, CONFIG);
        var flag = config.define("fixtureFlag", true);
        config.onChange(() -> {
            if (!flag.get()) reloaded = true;
        }).register();
        fluid = BarelyCoreFluids.register(FixtureMod.ID, "tinted_water", TINT);
    }

    BlockPos place(ServerPlayer player) {
        BlockPos pos = player.blockPosition().relative(player.getDirection(), 3);
        var level = player.level();
        level.setBlock(pos.below(), net.minecraft.world.level.block.Blocks.GLASS.defaultBlockState(), Block.UPDATE_ALL);
        if (!((BucketItem) fluid.bucket().get()).emptyContents(player, level, pos, null)) {
            throw new AssertionError("Fixture fluid did not place");
        }
        return pos;
    }
}
