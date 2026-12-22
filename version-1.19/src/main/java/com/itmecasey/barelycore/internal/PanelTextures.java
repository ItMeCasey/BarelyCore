package com.itmecasey.barelycore.internal;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.internal.appearance.Appearance;
import com.itmecasey.barelycore.internal.theme.ThemeImage;
import com.mojang.blaze3d.platform.NativeImage;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.resources.ResourceLocation;

/** Pictures made for one size, such as noise panels and theme parts, generated once and drawn as one texture. */
public final class PanelTextures {
    private static final int KEPT = 256;

    private record Key(int argb, int width, int height) {}

    private static final Map<Object, String> CACHE = new LinkedHashMap<>(16, 0.75F, true);
    private static int made;

    private PanelTextures() {}

    /** How many textures have been generated, for the check that a frame does not make new ones. */
    public static int made() {
        return made;
    }

    public static void draw(Canvas canvas, Appearance appearance, int argb, int x, int y, int width, int height) {
        if (width <= 0 || height <= 0) return;
        String path = path(new Key(argb, width, height), width, height, () -> appearance.pixels(argb, width, height));
        canvas.texture("barelycore", path, x, y, 0, 0, width, height, width, height, 0xFFFFFFFF);
    }

    /** The texture kept under {@code key}, made from {@code pixels} the first time. */
    static String path(Object key, int width, int height, Supplier<int[]> pixels) {
        String path = CACHE.get(key);
        if (path == null) {
            path = upload(pixels.get(), width, height);
            CACHE.put(key, path);
            Iterator<String> oldest = CACHE.values().iterator();
            while (CACHE.size() > KEPT) {
                release(oldest.next());
                oldest.remove();
            }
        }
        return path;
    }

    public static void clear() {
        CACHE.values().forEach(PanelTextures::release);
        CACHE.clear();
    }

    private static String upload(int[] pixels, int width, int height) {
        String path = "generated/panel_" + ++made;
        register(id(path), pixels, width, height);
        return path;
    }

    private static void register(ResourceLocation name, int[] pixels, int width, int height) {
        NativeImage image = new NativeImage(width, height, false);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int argb = pixels[y * width + x];
                // This version's images are ABGR.
                image.setPixelRGBA(x, y, argb & 0xFF00FF00 | (argb & 0xFF) << 16 | argb >> 16 & 0xFF);
            }
        }
        Minecraft.getInstance().getTextureManager().register(name, new DynamicTexture(image));
    }

    /** Puts a picture in the place of one of Minecraft's textures. */
    static void replace(String path, ThemeImage image) {
        register(Ids.of("minecraft", path), image.pixels(), image.width(), image.height());
    }

    /** Lets Minecraft load its own texture again. */
    static void restore(String path) {
        // Releasing is not enough: 1.19.2 keeps the released texture, which then draws black.
        ResourceLocation id = Ids.of("minecraft", path);
        Minecraft.getInstance().getTextureManager().register(id, new SimpleTexture(id));
    }

    private static void release(String path) {
        Minecraft.getInstance().getTextureManager().release(id(path));
    }

    private static ResourceLocation id(String path) {
        return Ids.of("barelycore", path);
    }
}
