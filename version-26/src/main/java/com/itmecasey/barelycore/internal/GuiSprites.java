package com.itmecasey.barelycore.internal;

import com.itmecasey.barelycore.internal.theme.ThemeImage;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;

/** Minecraft's GUI pictures, which this version keeps in one atlas. */
final class GuiSprites {
    private GuiSprites() {
    }

    private static TextureAtlas atlas() {
        return Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.GUI);
    }

    /** The sprite of that name; a new object after every resource reload. */
    static Object sprite(String name) {
        return atlas().getSprite(Identifier.fromNamespaceAndPath("minecraft", name));
    }

    /** Writes a picture of the same size over a sprite. */
    static void write(Object target, ThemeImage image) {
        TextureAtlasSprite sprite = (TextureAtlasSprite) target;
        if (sprite.contents().width() != image.width() || sprite.contents().height() != image.height()) {
            return;
        }
        // Its place in the atlas past the padding, which only the texture coordinates include.
        int left = Math.round(sprite.getU0() * atlas().getTexture().getWidth(0));
        int top = Math.round(sprite.getV0() * atlas().getTexture().getHeight(0));
        try (NativeImage picture = new NativeImage(image.width(), image.height(), false)) {
            for (int y = 0; y < image.height(); y++) {
                for (int x = 0; x < image.width(); x++) {
                    picture.setPixel(x, y, image.at(x, y));
                }
            }
            AtlasWriter.write(atlas(), picture, left, top);
        }
    }
}
