package com.itmecasey.barelycore.api.client;

import com.mojang.blaze3d.platform.InputConstants;

/** Turns this version's button numbers into {@link MouseKey}. */
public final class MouseKeys {
    private MouseKeys() {
    }

    public static MouseKey of(int button) {
        if (button == InputConstants.MOUSE_BUTTON_LEFT) {
            return MouseKey.LEFT;
        }
        return button == InputConstants.MOUSE_BUTTON_RIGHT ? MouseKey.RIGHT : MouseKey.OTHER;
    }
}
