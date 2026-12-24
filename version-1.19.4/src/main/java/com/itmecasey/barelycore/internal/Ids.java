package com.itmecasey.barelycore.internal;

import net.minecraft.resources.ResourceLocation;

/** Resource ids are built differently on each version. */
public final class Ids {
    private Ids() {
    }

    @SuppressWarnings("removal") // only Forge marks it; the ways it leaves return null for a bad id instead of saying what is wrong
    public static ResourceLocation of(String namespace, String path) {
        return new ResourceLocation(namespace, path);
    }

    @SuppressWarnings("removal") // as above
    public static ResourceLocation parse(String id) {
        return new ResourceLocation(id);
    }
}
