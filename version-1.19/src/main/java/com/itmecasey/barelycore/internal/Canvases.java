package com.itmecasey.barelycore.internal;

import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.resources.Resource;

/** The version-specific lookups the shared code needs. */
public final class Canvases {
    private Canvases() {
    }

    static Optional<Resource> themeResource(String id) {
        return Minecraft.getInstance().getResourceManager()
                .getResource(Ids.of("barelycore", "themes/" + id + ".json"));
    }
}
