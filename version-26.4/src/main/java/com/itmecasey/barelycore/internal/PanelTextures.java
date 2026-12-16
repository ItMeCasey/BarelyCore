package com.itmecasey.barelycore.internal;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.internal.appearance.Appearance;
import com.mojang.blaze3d.platform.NativeImage;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.MipmapStrategy;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.client.renderer.texture.TextureProvider2d;
import net.minecraft.client.resources.metadata.texture.TextureMetadataSection;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.resources.Identifier;

/** Noise and gradient panels, generated once per size and color and drawn as one texture after that. */
public final class PanelTextures {
    private static final int KEPT = 48;

    private record Key(int argb, int width, int height) {}

    private static final Map<Key, String> CACHE = new LinkedHashMap<>(16, 0.75F, true);
    private static int made;

    private PanelTextures() {}

    /** How many textures have been generated, for the check that a frame does not make new ones. */
    public static int made() {
        return made;
    }

    public static void draw(Canvas canvas, Appearance appearance, int argb, int x, int y, int width, int height) {
        if (width <= 0 || height <= 0) return;
        Key key = new Key(argb, width, height);
        String path = CACHE.get(key);
        if (path == null) {
            path = upload(appearance.pixels(argb, width, height), width, height);
            CACHE.put(key, path);
            Iterator<String> oldest = CACHE.values().iterator();
            while (CACHE.size() > KEPT) {
                release(oldest.next());
                oldest.remove();
            }
        }
        canvas.texture("barelycore", path, x, y, 0, 0, width, height, width, height, 0xFFFFFFFF);
    }

    public static void clear() {
        CACHE.values().forEach(PanelTextures::release);
        CACHE.clear();
    }

    private static String upload(int[] pixels, int width, int height) {
        String path = "generated/panel_" + ++made;
        // This version loads a texture from its provider when it is first drawn, and again after a resource reload.
        Minecraft.getInstance().getTextureManager().registerProvider(id(path), new TextureProvider2d() {
            @Override
            public TextureContents prepareState(ResourceManager resources, Identifier identifier) {
                NativeImage image = new NativeImage(width, height, false);
                for (int y = 0; y < height; y++) {
                    for (int x = 0; x < width; x++) {
                        image.setPixel(x, y, pixels[y * width + x]);
                    }
                }
                return new TextureContents(image, new TextureMetadataSection(false, true, MipmapStrategy.AUTO, 0.0F));
            }
        });
        return path;
    }

    private static void release(String path) {
        Minecraft.getInstance().getTextureManager().release(id(path));
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("barelycore", path);
    }
}
