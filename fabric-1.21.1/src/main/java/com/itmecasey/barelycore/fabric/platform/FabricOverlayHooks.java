package com.itmecasey.barelycore.fabric.platform;

import com.itmecasey.barelycore.internal.client.overlay.OverlayResources;
import com.itmecasey.barelycore.internal.client.overlay.WorldOverlayRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.resource.IdentifiableResourceReloadListener;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.PreparableReloadListener;

/** Fabric's events for the block overlay engine. */
final class FabricOverlayHooks {
    private FabricOverlayHooks() {
    }

    static void install() {
        PreparableReloadListener listener = OverlayResources.listener();
        ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(new IdentifiableResourceReloadListener() {
            @Override
            public ResourceLocation getFabricId() {
                return ResourceLocation.fromNamespaceAndPath("barelycore", "block_overlays");
            }

            @Override
            public java.util.concurrent.CompletableFuture<Void> reload(PreparationBarrier barrier,
                    net.minecraft.server.packs.resources.ResourceManager resources,
                    net.minecraft.util.profiling.ProfilerFiller prepare, net.minecraft.util.profiling.ProfilerFiller apply,
                    java.util.concurrent.Executor background, java.util.concurrent.Executor main) {
                return listener.reload(barrier, resources, prepare, apply, background, main);
            }
        });
        ClientChunkEvents.CHUNK_UNLOAD.register((level, chunk) -> OverlayResources.chunkUnloaded(level, chunk.getPos()));
        ClientTickEvents.END_CLIENT_TICK.register(client -> OverlayResources.tick());
        // The camera rotation is already on the model view matrix here.
        WorldRenderEvents.AFTER_ENTITIES.register(context ->
                WorldOverlayRenderer.render(new PoseStack(), Minecraft.getInstance().renderBuffers().bufferSource(), context.camera(), true));
        WorldRenderEvents.AFTER_TRANSLUCENT.register(context ->
                WorldOverlayRenderer.render(new PoseStack(), Minecraft.getInstance().renderBuffers().bufferSource(), context.camera(), false));
    }
}
