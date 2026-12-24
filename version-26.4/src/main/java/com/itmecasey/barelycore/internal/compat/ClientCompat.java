package com.itmecasey.barelycore.internal.compat;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import org.joml.Quaternionfc;

/** Client calls as Minecraft 26.4 names them; only loaded on a client. */
public final class ClientCompat {
    private ClientCompat() {}

    public static void rotate(PoseStack stack, Quaternionfc rotation) {
        stack.rotate(rotation);
    }

    /** The packed light at a block, for drawing something there. */
    public static int light(net.minecraft.client.multiplayer.ClientLevel level, net.minecraft.core.BlockPos pos) {
        return net.minecraft.util.LightCoordsUtil.getLightCoords(level, pos);
    }

    public static Screen screen(Minecraft client) {
        return client.gui.screen();
    }

    public static boolean onTitleScreen(Minecraft client) {
        return client.gui.overlay() == null && screen(client) instanceof TitleScreen;
    }

    public static InputConstants.Key keyboardKey(int code) {
        return InputConstants.Type.KEYBOARD.getOrCreate(code);
    }

    /** A texture as a block face draws it: shaded, untinted, in the layer its transparency needs. */
    @SuppressWarnings("deprecation") // NeoForge's replacement does not exist on the other loaders, and this class is shared
    public static net.minecraft.client.resources.model.geometry.BakedQuad.MaterialInfo material(
            net.minecraft.client.resources.model.sprite.Material.Baked material) {
        var transparency = material.forceTranslucent() ? com.mojang.blaze3d.platform.Transparency.TRANSLUCENT
                : material.sprite().contents().computeTransparency(0, 0, 1, 1);
        return net.minecraft.client.resources.model.geometry.BakedQuad.MaterialInfo.of(material, transparency, -1, null, 0);
    }
}
