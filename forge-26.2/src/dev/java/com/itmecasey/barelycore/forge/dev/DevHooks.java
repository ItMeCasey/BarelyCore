package com.itmecasey.barelycore.forge.dev;

import com.itmecasey.barelycore.dev.ShowcaseTour;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;

/** Development hooks. Only built with -PdevTools. */
public final class DevHooks {
    private DevHooks() {
    }

    public static void install() {
        if (FMLEnvironment.dist.isClient()) {
            TickEvent.ClientTickEvent.Post.BUS.addListener((TickEvent.ClientTickEvent.Post event) -> ShowcaseTour.tick());
        }
    }
}
