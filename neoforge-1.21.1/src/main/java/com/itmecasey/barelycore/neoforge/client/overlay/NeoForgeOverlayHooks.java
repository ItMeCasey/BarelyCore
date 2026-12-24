package com.itmecasey.barelycore.neoforge.client.overlay;

import com.itmecasey.barelycore.internal.client.overlay.OverlayResources;
import com.itmecasey.barelycore.internal.client.overlay.WorldOverlayRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;

/** NeoForge's events for the block overlay engine. */
@EventBusSubscriber(modid = "barelycore", value = Dist.CLIENT)
public final class NeoForgeOverlayHooks {
    private NeoForgeOverlayHooks() {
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
    public static void render(RenderLevelStageEvent event) {
        boolean items = event.getStage() == RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES;
        if (!items && event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        // The camera rotation is already on the model view matrix here.
        var stack = new PoseStack();
        WorldOverlayRenderer.render(stack, Minecraft.getInstance().renderBuffers().bufferSource(), event.getCamera(), items);
    }

    /** Reload listeners are added on the mod bus. */
    @SuppressWarnings("removal") // newer NeoForge picks the bus itself; the older 21.1 versions this build allows need it named
    @EventBusSubscriber(modid = "barelycore", value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class Reload {
        private Reload() {
        }

        @SubscribeEvent
        public static void reload(RegisterClientReloadListenersEvent event) {
            event.registerReloadListener(OverlayResources.listener());
        }
    }
}
