package com.itmecasey.barelycore.internal;

import net.minecraft.resources.ResourceLocation;

/** Resource ids are built differently on each version. */
public final class Ids {
    private Ids() {
    }

    public static ResourceLocation of(String namespace, String path) {
        return ResourceLocation.fromNamespaceAndPath(namespace, path);
    }
}
