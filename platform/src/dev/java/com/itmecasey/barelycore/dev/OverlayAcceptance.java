package com.itmecasey.barelycore.dev;

import com.itmecasey.barelycore.api.client.overlay.BlockOverlays;
import com.itmecasey.barelycore.internal.client.overlay.OverlayResources;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import java.util.UUID;
import java.util.Set;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.slf4j.LoggerFactory;

/** Exercises the shipped resource parser, chunk index, reload and stale-block culling. */
public final class OverlayAcceptance {
    private static final String LABEL = "Resource pack overlay";
    private static BlockPos target;
    private static Vec3 origin;
    private static Vec3 distant;
    private static ClientLevel initialLevel;
    private static BlockState previous;
    private static CompletableFuture<Void> reload;
    private static int phase;
    private static int ticks;

    private OverlayAcceptance() {}

    public static boolean ready() {
        if (System.getenv("BARELYCORE_SHOTS") == null || phase == 8) return true;
        var client = Minecraft.getInstance();
        var server = client.getSingleplayerServer();
        if (client.level == null || client.player == null || server == null) return true;
        if (++ticks > 1500) throw new AssertionError("Overlay acceptance timed out in phase " + phase);
        if (phase == 0) {
            initialLevel = client.level;
            origin = client.player.position();
            distant = origin.add(1024, 0, 0);
            target = client.player.blockPosition().relative(client.player.getDirection().getOpposite(), 3);
            previous = client.level.getBlockState(target);
            server.execute(() -> server.overworld().setBlock(target, Blocks.DIAMOND_BLOCK.defaultBlockState(), Block.UPDATE_ALL));
            phase++;
        } else if (phase == 1 && discovered(client)) {
            check("overlay resource discovers a matching block");
            if (!labels(client).contains("Tag-selected overlay")) throw new AssertionError("Block tag overlay was not discovered");
            check("overlay resource discovers a block by tag");
            reload = client.reloadResourcePacks();
            phase++;
        } else if (phase == 2 && reload.isDone()) {
            reload.join();
            if (discovered(client)) {
                check("overlay resource survives resource reload");
                teleport(server, client.player.getUUID(), server.overworld(), distant);
                phase++;
            }
        } else if (phase == 3 && !client.level.getChunkSource().hasChunk(target.getX() >> 4, target.getZ() >> 4)) {
            if (discovered(client)) throw new AssertionError("Unloaded chunk still has an overlay");
            check("overlay resource culls unloaded chunks");
            teleport(server, client.player.getUUID(), server.overworld(), origin);
            phase++;
        } else if (phase == 4 && discovered(client)) {
            check("overlay resource discovers the block again on chunk return");
            var nether = java.util.Objects.requireNonNull(server.getLevel(Level.NETHER));
            teleport(server, client.player.getUUID(), nether, new Vec3(0, 100, 0));
            phase++;
        } else if (phase == 5 && client.level.dimension() == Level.NETHER
                && OverlayResources.visible(initialLevel, Vec3.atCenterOf(target)).isEmpty()) {
            if (discovered(client)) throw new AssertionError("Overlay leaked through the dimension transition");
            check("overlay resource clears its index on dimension change");
            teleport(server, client.player.getUUID(), server.overworld(), origin);
            phase++;
        } else if (phase == 6 && client.level.dimension() == Level.OVERWORLD && discovered(client)) {
            check("overlay resource rebuilds its index on dimension return");
            server.execute(() -> server.overworld().setBlock(target, previous, Block.UPDATE_ALL));
            phase++;
        } else if (phase == 7 && !client.level.getBlockState(target).is(Blocks.DIAMOND_BLOCK)) {
            if (discovered(client)) throw new AssertionError("Replaced block still has its old overlay");
            check("overlay resource stops drawing replaced blocks");
            phase++;
        }
        return phase == 8;
    }

    private static void teleport(MinecraftServer server, UUID playerId, ServerLevel destination, Vec3 pos) {
        server.execute(() -> {
            var player = java.util.Objects.requireNonNull(server.getPlayerList().getPlayer(playerId));
            player.teleportTo(destination, pos.x, pos.y, pos.z, Set.of(), player.getYRot(), player.getXRot(), false);
        });
    }

    private static boolean discovered(Minecraft client) {
        return labels(client).contains(LABEL);
    }

    private static java.util.List<String> labels(Minecraft client) {
        return OverlayResources.visible(client.level, Vec3.atCenterOf(target)).stream()
                .filter(entry -> entry.pos().equals(target))
                .flatMap(entry -> entry.elements().stream())
                .filter(BlockOverlays.Text.class::isInstance)
                .map(BlockOverlays.Text.class::cast).map(BlockOverlays.Text::value).toList();
    }

    private static void check(String label) {
        LoggerFactory.getLogger("barelycore").info("BARELYCORE-SHOTS PASS {}", label);
    }
}
