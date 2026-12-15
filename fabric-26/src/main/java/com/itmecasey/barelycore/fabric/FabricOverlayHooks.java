package com.itmecasey.barelycore.fabric;

import com.itmecasey.barelycore.internal.client.overlay.OverlayResources;
import com.itmecasey.barelycore.internal.client.overlay.WorldOverlayRenderer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;

/** Fabric's events for the block overlay engine. */
final class FabricOverlayHooks {
    private FabricOverlayHooks() {
    }

    static void install() {
        ResourceLoader.get(PackType.CLIENT_RESOURCES).registerReloadListener(
                Identifier.fromNamespaceAndPath("barelycore", "block_overlays"), OverlayResources.listener());
        ClientChunkEvents.CHUNK_UNLOAD.register((level, chunk) -> OverlayResources.chunkUnloaded(level, chunk.getPos()));
        ClientTickEvents.END_CLIENT_TICK.register(client -> OverlayResources.tick());
        LevelRenderEvents.COLLECT_SUBMITS.register(context ->
                WorldOverlayRenderer.render(context.poseStack(), context.submitNodeCollector(), context.levelState()));
    }
}
