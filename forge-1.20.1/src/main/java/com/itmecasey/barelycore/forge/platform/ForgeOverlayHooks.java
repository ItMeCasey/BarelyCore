package com.itmecasey.barelycore.forge.platform;

import com.itmecasey.barelycore.internal.client.overlay.OverlayResources;
import com.itmecasey.barelycore.internal.client.overlay.WorldOverlayRenderer;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.eventbus.api.IEventBus;

/** Forge's events for the block overlay engine. */
final class ForgeOverlayHooks {
    private ForgeOverlayHooks() {
    }

    static void install(IEventBus modBus) {
        modBus.addListener((RegisterClientReloadListenersEvent event) ->
                event.registerReloadListener(OverlayResources.listener()));
        MinecraftForge.EVENT_BUS.addListener((ChunkEvent.Unload event) ->
                OverlayResources.chunkUnloaded(event.getLevel(), event.getChunk().getPos()));
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent event) -> {
            if (event.phase == TickEvent.Phase.END) OverlayResources.tick();
        });
        MinecraftForge.EVENT_BUS.addListener(ForgeOverlayHooks::render);
    }

    private static void render(RenderLevelStageEvent event) {
        boolean items = event.getStage() == RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES;
        if (!items && event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        WorldOverlayRenderer.render(event.getPoseStack(), Minecraft.getInstance().renderBuffers().bufferSource(), event.getCamera(), items);
    }
}
