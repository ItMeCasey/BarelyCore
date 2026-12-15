package com.itmecasey.barelycore.dev;

import com.itmecasey.barelycore.api.client.overlay.BlockOverlays;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.slf4j.LoggerFactory;

/** Flat-world smoke fixture for the native render submissions. */
public final class OverlayDemo {
    private static final ResourceLocation ID = new ResourceLocation("barelycore", "test_overlay");
    private static boolean installed;
    private static boolean resolved;

    private OverlayDemo() {}

    public static void tick() {
        if (installed || (System.getenv("BARELYCORE_SHOTS") == null && System.getenv("BARELYCORE_LIVE_PREVIEW") == null)) return;
        var client = Minecraft.getInstance();
        if (client.level == null || client.player == null) return;
        var level = client.level;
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
        BlockOverlays.put(level, new ResourceLocation(ID.getNamespace(), ID.getPath() + "_item"), new BlockOverlays.Definition(pos, null, new Vec3(0, .8, 0), 12,
                state -> true, (view, anchor) -> List.of(new BlockOverlays.Item(
                        new ResourceLocation("iron_ingot"), .3))));
        BlockOverlays.put(level, new ResourceLocation(ID.getNamespace(), ID.getPath() + "_bar"), new BlockOverlays.Definition(pos, null, new Vec3(0, .55, 0), 12,
                state -> true, (view, anchor) -> List.of(new BlockOverlays.Bar(
                        view.getGameTime() % 100, 100, .8, .08, 0xFF68D66B, 0xFF333333))));
        BlockOverlays.put(level, new ResourceLocation(ID.getNamespace(), ID.getPath() + "_texture"), new BlockOverlays.Definition(pos, client.player.getDirection().getOpposite(),
                new Vec3(0, .18, 0), 12, state -> true, (view, anchor) -> List.of(new BlockOverlays.Texture(
                        new ResourceLocation("barelycore", "textures/misc/overlay_white.png"), .24, .24, 0xFF59AEFF))));
        // TreeGeneratorOverlay example with a sapling item and a live growth fraction.
        BlockOverlays.put(level, new ResourceLocation(ID.getNamespace(), ID.getPath() + "_tree_label"), new BlockOverlays.Definition(adjacent, null,
                new Vec3(0, 1.1, 0), 12, state -> true, (view, anchor) -> List.of(
                        new BlockOverlays.Text("Tree generator", .18, 0xFFFFFFFF))));
        BlockOverlays.put(level, new ResourceLocation(ID.getNamespace(), ID.getPath() + "_tree_item"), new BlockOverlays.Definition(adjacent, null,
                new Vec3(0, .8, 0), 12, state -> true, (view, anchor) -> List.of(new BlockOverlays.Item(
                        new ResourceLocation("oak_sapling"), .3))));
        BlockOverlays.put(level, new ResourceLocation(ID.getNamespace(), ID.getPath() + "_tree_growth"), new BlockOverlays.Definition(adjacent, null,
                new Vec3(0, .55, 0), 12, state -> true, (view, anchor) -> List.of(new BlockOverlays.Bar(
                        (view.getGameTime() % 200) / 200.0, 1, .8, .08, 0xFF68D66B, 0xFF333333))));
        installed = true;
    }
}
