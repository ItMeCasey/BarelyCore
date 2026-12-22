package com.itmecasey.barelycore.dev;

import com.itmecasey.barelycore.api.client.overlay.BlockOverlays;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.slf4j.LoggerFactory;

/** Flat-world smoke fixture for the native render submissions. */
public final class OverlayDemo {
    private static final Identifier ID = Identifier.fromNamespaceAndPath("barelycore", "test_overlay");
    /** The level it was put in; coming back from another dimension makes a new one. */
    private static net.minecraft.client.multiplayer.ClientLevel installed;
    private static boolean resolved;

    private OverlayDemo() {}

    public static void tick() {
        if ((System.getenv("BARELYCORE_SHOTS") == null && System.getenv("BARELYCORE_LIVE_PREVIEW") == null)) return;
        var client = Minecraft.getInstance();
        if (client.level == null || client.player == null) return;
        var level = client.level;
        if (installed == level || level.dimension() != net.minecraft.world.level.Level.OVERWORLD) return;
        var pos = client.player.blockPosition().relative(client.player.getDirection(), 3).below();
        if (!level.getChunkSource().hasChunk(pos.getX() >> 4, pos.getZ() >> 4)) return;
        var adjacent = pos.east();
        BlockOverlays.put(level, ID, new BlockOverlays.Definition(pos, null, new Vec3(0, 1.1, 0), 12,
                state -> true, (view, anchor) -> {
                    if (!resolved) {
                        resolved = true;
                        LoggerFactory.getLogger("barelycore").info("BARELYCORE-SHOTS PASS overlay provider in world");
                    }
                    return List.of(new BlockOverlays.Text("Resource generator", .18, 0xFFFFFFFF),
                            new BlockOverlays.OutlineGroup(Set.of(pos, adjacent), 0xFFFFFF00, 0x3344BBFF, true));
                }));
        BlockOverlays.put(level, ID.withSuffix("_item"), new BlockOverlays.Definition(pos, null, new Vec3(0, .8, 0), 12,
                state -> true, (view, anchor) -> List.of(new BlockOverlays.Item(
                        Identifier.withDefaultNamespace("iron_ingot"), .3))));
        BlockOverlays.put(level, ID.withSuffix("_bar"), new BlockOverlays.Definition(pos, null, new Vec3(0, .55, 0), 12,
                state -> true, (view, anchor) -> List.of(new BlockOverlays.Bar(
                        view.getGameTime() % 100, 100, .8, .08, 0xFF68D66B, 0xFF333333))));
        BlockOverlays.put(level, ID.withSuffix("_texture"), new BlockOverlays.Definition(pos, client.player.getDirection().getOpposite(),
                new Vec3(0, .18, 0), 12, state -> true, (view, anchor) -> List.of(new BlockOverlays.Texture(
                        Identifier.fromNamespaceAndPath("barelycore", "textures/misc/overlay_white.png"), .24, .24, 0xFF59AEFF))));
        // Two models beside each other, one lit by the block it hangs in and one at full brightness, bobbing.
        for (int i = 0; i < 2; i++) {
            boolean bright = i == 1;
            BlockOverlays.put(level, ID.withSuffix("_model" + i), new BlockOverlays.Definition(pos.west(2 + i), null, Vec3.ZERO, 12,
                    state -> true, (view, anchor) -> List.of(new BlockOverlays.Model(
                            Identifier.withDefaultNamespace("lectern"), .5,
                            new Vec3(0, 1.4 + .05 * Math.sin(System.currentTimeMillis() / 400.0), 0), bright))));
        }
        // TreeGeneratorOverlay example with a sapling item and a live growth fraction.
        BlockOverlays.put(level, ID.withSuffix("_tree_label"), new BlockOverlays.Definition(adjacent, null,
                new Vec3(0, 1.1, 0), 12, state -> true, (view, anchor) -> List.of(
                        new BlockOverlays.Text("Tree generator", .18, 0xFFFFFFFF))));
        BlockOverlays.put(level, ID.withSuffix("_tree_item"), new BlockOverlays.Definition(adjacent, null,
                new Vec3(0, .8, 0), 12, state -> true, (view, anchor) -> List.of(new BlockOverlays.Item(
                        Identifier.withDefaultNamespace("oak_sapling"), .3))));
        BlockOverlays.put(level, ID.withSuffix("_tree_growth"), new BlockOverlays.Definition(adjacent, null,
                new Vec3(0, .55, 0), 12, state -> true, (view, anchor) -> List.of(new BlockOverlays.Bar(
                        (view.getGameTime() % 200) / 200.0, 1, .8, .08, 0xFF68D66B, 0xFF333333))));
        installed = level;
    }
}
