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

    public static Screen screen(Minecraft client) {
        return client.gui.screen();
    }

    public static boolean onTitleScreen(Minecraft client) {
        return client.gui.overlay() == null && screen(client) instanceof TitleScreen;
    }

    public static InputConstants.Key keyboardKey(int code) {
        return InputConstants.Type.KEYBOARD.getOrCreate(code);
    }
}
