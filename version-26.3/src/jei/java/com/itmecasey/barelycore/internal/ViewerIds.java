package com.itmecasey.barelycore.internal;

import net.minecraft.resources.Identifier;

public final class ViewerIds {
    private ViewerIds() {
    }

    public static Identifier plugin() {
        return Identifier.fromNamespaceAndPath("barelycore", "jei");
    }
}
