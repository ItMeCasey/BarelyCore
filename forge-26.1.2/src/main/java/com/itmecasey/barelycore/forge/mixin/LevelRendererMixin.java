package com.itmecasey.barelycore.forge.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.itmecasey.barelycore.internal.client.overlay.WorldOverlayRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Forge has no event for adding level geometry, so block overlays join after the level's own features. */
@Mixin(LevelRenderer.class)
public class LevelRendererMixin {
    @Inject(method = "submitEntities", at = @At("TAIL"))
    private void barelycore$overlays(PoseStack stack, LevelRenderState state, SubmitNodeCollector collector, CallbackInfo info) {
        WorldOverlayRenderer.render(stack, collector, state);
    }
}
