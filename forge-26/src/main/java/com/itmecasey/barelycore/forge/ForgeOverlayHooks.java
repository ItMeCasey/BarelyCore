package com.itmecasey.barelycore.forge;

import com.itmecasey.barelycore.internal.client.overlay.OverlayResources;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.ChunkEvent;

/** Forge's events for the block overlay engine; drawing is {@code LevelRendererMixin}. */
final class ForgeOverlayHooks {
    private ForgeOverlayHooks() {
    }

    static void install() {
        RegisterClientReloadListenersEvent.BUS.addListener((RegisterClientReloadListenersEvent event) ->
                event.registerReloadListener(OverlayResources.listener()));
        ChunkEvent.Unload.BUS.addListener((ChunkEvent.Unload event) ->
                OverlayResources.chunkUnloaded(event.getLevel(), event.getChunk().getPos()));
        TickEvent.ClientTickEvent.Post.BUS.addListener((TickEvent.ClientTickEvent.Post event) -> OverlayResources.tick());
    }
}
