package com.itmecasey.barelycore.neoforge.client.overlay;

import com.itmecasey.barelycore.internal.client.overlay.OverlayResources;
import com.itmecasey.barelycore.internal.client.overlay.WorldOverlayRenderer;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;

/** NeoForge's events for the block overlay engine. */
@EventBusSubscriber(modid = "barelycore", value = Dist.CLIENT)
public final class NeoForgeOverlayHooks {
    private NeoForgeOverlayHooks() {
    }

    @SubscribeEvent
    public static void reload(AddClientReloadListenersEvent event) {
        event.addListener(Identifier.fromNamespaceAndPath("barelycore", "block_overlays"), OverlayResources.listener());
    }

    @SubscribeEvent
    public static void unload(ChunkEvent.Unload event) {
        OverlayResources.chunkUnloaded(event.getLevel(), event.getChunk().getPos());
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        OverlayResources.tick();
    }

    @SubscribeEvent
    public static void render(SubmitCustomGeometryEvent event) {
        WorldOverlayRenderer.render(event.getPoseStack(), event.getSubmitNodeCollector(), event.getLevelRenderState());
    }
}
