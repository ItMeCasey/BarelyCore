package com.itmecasey.barelycore.internal;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;

/** Whether a keyboard key is down right now. The call for it differs between Minecraft versions. */
public final class KeyState {
    private KeyState() {
    }

    /** {@code name} is what a key mapping saves. */
    public static boolean down(String name) {
        InputConstants.Key key = InputConstants.getKey(name);
        return key.getType() == InputConstants.Type.KEYSYM && !key.equals(InputConstants.UNKNOWN) && InputConstants.isKeyDown(Minecraft.getInstance().getWindow().getWindow(), key.getValue());
    }
}
