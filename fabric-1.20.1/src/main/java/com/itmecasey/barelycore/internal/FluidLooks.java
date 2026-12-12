package com.itmecasey.barelycore.internal;

import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandler;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandlerRegistry;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.level.material.Fluid;

/** How a fluid is drawn, from the handler the world renderer uses. */
public final class FluidLooks {
    private FluidLooks() {
    }

    private static FluidRenderHandler handler(Fluid fluid) {
        return FluidRenderHandlerRegistry.INSTANCE.get(fluid);
    }

    public static TextureAtlasSprite stillSprite(Fluid fluid) {
        return handler(fluid).getFluidSprites(null, null, fluid.defaultFluidState())[0];
    }

    /** Opaque ARGB, or white when the fluid has no tint. */
    public static int tint(Fluid fluid) {
        return 0xFF000000 | handler(fluid).getFluidColor(null, null, fluid.defaultFluidState());
    }
}
