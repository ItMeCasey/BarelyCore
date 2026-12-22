package com.itmecasey.barelycore.internal;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.renderer.texture.TextureAtlas;

/** Writes into an atlas that is already on the graphics card. */
final class AtlasWriter {
    private AtlasWriter() {
    }

    static void write(TextureAtlas atlas, NativeImage picture, int left, int top) {
        RenderSystem.getDevice().createCommandEncoder().writeToTexture(atlas.getTexture(), picture, 0, 0, left, top, picture.getWidth(), picture.getHeight(), 0, 0);
    }
}
