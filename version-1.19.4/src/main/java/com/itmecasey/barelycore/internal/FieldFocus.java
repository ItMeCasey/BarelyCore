package com.itmecasey.barelycore.internal;

import net.minecraft.client.gui.components.EditBox;

/** This version's way to give a text box the keyboard. */
final class FieldFocus {
    private FieldFocus() {
    }

    static void set(EditBox field, boolean focused) {
        field.setFocused(focused);
    }
}
