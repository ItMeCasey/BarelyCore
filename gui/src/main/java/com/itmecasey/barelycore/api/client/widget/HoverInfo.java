package com.itmecasey.barelycore.api.client.widget;

import java.util.List;
import net.minecraft.network.chat.Component;

/** A widget with a tooltip that depends on what it shows. The screen draws it after everything else. */
public interface HoverInfo {
    /** The tooltip lines for a pointer position in screen pixels; empty for no tooltip. */
    List<Component> tooltip(int mouseX, int mouseY);

    /** True when this tooltip is shown instead of that of an item in a menu slot under it. */
    default boolean replacesSlotTooltip() {
        return false;
    }
}
