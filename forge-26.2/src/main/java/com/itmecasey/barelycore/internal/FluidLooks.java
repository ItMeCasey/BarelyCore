package com.itmecasey.barelycore.internal;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.data.AtlasIds;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;

/** How a fluid is drawn, from the fluid type's client extensions. */
public final class FluidLooks {
    private FluidLooks() {
    }

    public static TextureAtlasSprite stillSprite(Fluid fluid) {
        return Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.BLOCKS)
                .getSprite(IClientFluidTypeExtensions.of(fluid).getStillTexture());
    }

    public static int tint(Fluid fluid) {
        return IClientFluidTypeExtensions.of(fluid).getTintColor();
    }
}
