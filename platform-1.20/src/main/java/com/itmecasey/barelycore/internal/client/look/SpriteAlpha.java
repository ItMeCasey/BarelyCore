package com.itmecasey.barelycore.internal.client.look;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.LoggerFactory;

/** How see-through the part of a texture that a quad shows is, which decides the layer it is drawn in. */
public final class SpriteAlpha {
    /** A texture whose file cannot be read, such as one a mod draws while loading; cutout shows its holes. */
    private static final Picture UNKNOWN = new Picture(0, 0, new byte[0]);
    /** Baking pulls texture corners in a little; within this many pixels of an edge counts as on it. */
    private static final float EDGE = 0.1F;

    private final Map<ResourceLocation, Picture> pictures = new ConcurrentHashMap<>();
    private final Function<ResourceLocation, Picture> reader;

    /** The alpha of every pixel of a texture file, with the frames of an animated one below each other. */
    public record Picture(int width, int height, byte[] alpha) {
    }

    public SpriteAlpha() {
        this(SpriteAlpha::read);
    }

    SpriteAlpha(Function<ResourceLocation, Picture> reader) {
        this.reader = reader;
    }

    public LookModel.Layer layer(BakedQuad quad) {
        TextureAtlasSprite sprite = quad.getSprite();
        Picture picture = pictures.computeIfAbsent(sprite.contents().name(), reader);
        int width = sprite.contents().width();
        int height = sprite.contents().height();
        if (picture.width() < width || picture.height() < height) {
            return LookModel.Layer.CUTOUT;
        }
        int[] vertices = quad.getVertices();
        int stride = vertices.length / 4;
        float u1 = Float.MAX_VALUE;
        float v1 = Float.MAX_VALUE;
        float u2 = -Float.MAX_VALUE;
        float v2 = -Float.MAX_VALUE;
        for (int i = 0; i < vertices.length; i += stride) {
            float u = (Float.intBitsToFloat(vertices[i + 4]) - sprite.getU0()) / (sprite.getU1() - sprite.getU0()) * width;
            float v = (Float.intBitsToFloat(vertices[i + 5]) - sprite.getV0()) / (sprite.getV1() - sprite.getV0()) * height;
            u1 = Math.min(u1, u);
            v1 = Math.min(v1, v);
            u2 = Math.max(u2, u);
            v2 = Math.max(v2, v);
        }
        return layer(picture, width, height, from(u1, width), from(v1, height), to(u2, width), to(v2, height));
    }

    private static int from(float at, int size) {
        return Math.max(0, Math.min(size - 1, (int) Math.floor(at + EDGE)));
    }

    private static int to(float at, int size) {
        return Math.max(1, Math.min(size, (int) Math.ceil(at - EDGE)));
    }

    /** Looks at the same part of every frame, because an animated texture must not change its layer. */
    private static LookModel.Layer layer(Picture picture, int width, int height, int x1, int y1, int x2, int y2) {
        boolean holes = false;
        for (int top = 0; top + height <= picture.height(); top += height) {
            for (int left = 0; left + width <= picture.width(); left += width) {
                for (int y = y1; y < Math.max(y2, y1 + 1); y++) {
                    for (int x = x1; x < Math.max(x2, x1 + 1); x++) {
                        int alpha = picture.alpha()[(top + y) * picture.width() + left + x] & 0xFF;
                        if (alpha != 0 && alpha != 255) {
                            return LookModel.Layer.TRANSLUCENT;
                        }
                        holes |= alpha == 0;
                    }
                }
            }
        }
        return holes ? LookModel.Layer.CUTOUT : LookModel.Layer.SOLID;
    }

    private static Picture read(ResourceLocation texture) {
        var file = Minecraft.getInstance().getResourceManager().getResource(texture.withPath("textures/" + texture.getPath() + ".png"));
        if (file.isEmpty()) {
            return UNKNOWN;
        }
        try (InputStream in = file.get().open(); NativeImage image = NativeImage.read(in)) {
            byte[] alpha = new byte[image.getWidth() * image.getHeight()];
            for (int y = 0; y < image.getHeight(); y++) {
                for (int x = 0; x < image.getWidth(); x++) {
                    alpha[y * image.getWidth() + x] = (byte) (image.getPixelRGBA(x, y) >>> 24);
                }
            }
            return new Picture(image.getWidth(), image.getHeight(), alpha);
        } catch (IOException broken) {
            LoggerFactory.getLogger("barelycore").warn("Could not read texture {}", texture, broken);
            return UNKNOWN;
        }
    }
}
