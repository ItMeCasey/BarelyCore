package com.itmecasey.barelycore.internal;

import com.itmecasey.barelycore.internal.theme.ThemeImage;
import com.mojang.blaze3d.platform.NativeImage;
import java.lang.reflect.Field;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;

/** Minecraft's GUI pictures, which this version keeps in one atlas. */
final class GuiSprites {
    private static Field pixels;

    private GuiSprites() {
    }

    /** The sprite of that name; a new object after every resource reload. */
    static Object sprite(String name) {
        return Minecraft.getInstance().getGuiSprites().getSprite(Ids.of("minecraft", name));
    }

    /** Writes a picture of the same size over a sprite. */
    static void write(Object target, ThemeImage image) {
        TextureAtlasSprite sprite = (TextureAtlasSprite) target;
        NativeImage kept = pixels(sprite.contents());
        if (kept.getWidth() != image.width() || kept.getHeight() != image.height()) {
            return;
        }
        for (int y = 0; y < image.height(); y++) {
            for (int x = 0; x < image.width(); x++) {
                int argb = image.at(x, y);
                // This version's images are ABGR.
                kept.setPixelRGBA(x, y, argb & 0xFF00FF00 | (argb & 0xFF) << 16 | argb >> 16 & 0xFF);
            }
        }
        Minecraft.getInstance().getTextureManager().getTexture(sprite.atlasLocation()).bind();
        sprite.uploadFirstFrame();
    }

    /** The sprite's own picture. The field is private and found by its type, as its name differs between loaders. */
    private static NativeImage pixels(SpriteContents contents) {
        try {
            if (pixels == null) {
                for (Field field : SpriteContents.class.getDeclaredFields()) {
                    if (field.getType() == NativeImage.class) {
                        field.setAccessible(true);
                        pixels = field;
                    }
                }
            }
            return (NativeImage) pixels.get(contents);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
