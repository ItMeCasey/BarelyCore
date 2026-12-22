package com.itmecasey.barelycore.internal;

import com.itmecasey.barelycore.internal.theme.ThemeImage;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;

/** The version-specific lookups the shared code needs. */
public final class Canvases {
    private Canvases() {
    }

    static Optional<Resource> themeResource(String id) {
        return Minecraft.getInstance().getResourceManager()
                .getResource(Identifier.fromNamespaceAndPath("barelycore", "themes/" + id + ".json"));
    }

    /** The time of day in the world, 0 to 23999; noon outside one. */
    static long dayTime() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.level == null ? 6000 : Math.floorMod(minecraft.level.getOverworldClockTime(), 24000L);
    }

    /** Where the pointer is, in GUI pixels. */
    static double pointerX() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.mouseHandler.getScaledXPos(minecraft.getWindow());
    }

    static double pointerY() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.mouseHandler.getScaledYPos(minecraft.getWindow());
    }

    /** Every theme file in the loaded packs and mods, by the name of the file. */
    static Map<String, Resource> themeFiles() {
        Map<String, Resource> found = new TreeMap<>();
        Minecraft.getInstance().getResourceManager().listResources("themes", id -> id.getNamespace().equals("barelycore")
                && id.getPath().endsWith(".json")).forEach((id, resource) -> found.put(
                        id.getPath().substring("themes/".length(), id.getPath().length() - ".json".length()), resource));
        return found;
    }

    /** The pixels of a texture such as {@code barelycore:textures/gui/x.png}. */
    static ThemeImage image(String texture) throws IOException {
        int colon = texture.indexOf(':');
        Resource resource = Minecraft.getInstance().getResourceManager().getResource(Identifier.fromNamespaceAndPath(
                colon < 0 ? "minecraft" : texture.substring(0, colon), texture.substring(colon + 1)))
                .orElseThrow(() -> new IOException("No texture " + texture));
        try (var in = resource.open(); NativeImage image = NativeImage.read(in)) {
            ThemeImage out = ThemeImage.blank(image.getWidth(), image.getHeight());
            for (int y = 0; y < out.height(); y++) {
                for (int x = 0; x < out.width(); x++) {
                    out.pixels()[y * out.width() + x] = image.getPixel(x, y);
                }
            }
            return out;
        }
    }
}
