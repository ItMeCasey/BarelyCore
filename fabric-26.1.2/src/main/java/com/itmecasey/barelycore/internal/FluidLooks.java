package com.itmecasey.barelycore.internal;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.world.level.material.Fluid;

/** How a fluid is drawn, from the same fluid model the world uses. */
public final class FluidLooks {
    private FluidLooks() {
    }

    private static FluidModel model(Fluid fluid) {
        return Minecraft.getInstance().getModelManager().getFluidStateModelSet().get(fluid.defaultFluidState());
    }

    public static TextureAtlasSprite stillSprite(Fluid fluid) {
        return model(fluid).stillMaterial().sprite();
    }

    /** Opaque ARGB, or white when the fluid has no tint. */
    public static int tint(Fluid fluid) {
        var source = model(fluid).tintSource();
        return source == null ? 0xFFFFFFFF : 0xFF000000 | source.color(fluid.defaultFluidState().createLegacyBlock());
    }
}
