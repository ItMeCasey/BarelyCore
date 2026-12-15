package com.itmecasey.barelycore.forge.dev;

import com.itmecasey.barelycore.dev.OverlayAcceptance;
import com.itmecasey.barelycore.dev.OverlayDemo;
import com.itmecasey.barelycore.dev.ShowcaseTour;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;

/** Development hooks. Only built with -PdevTools. */
public final class DevHooks {
    private DevHooks() {
    }

    public static void install() {
        com.itmecasey.barelycore.dev.ShowcaseTour.defineConfig();
        if (FMLEnvironment.dist.isClient()) {
            TickEvent.ClientTickEvent.Post.BUS.addListener((TickEvent.ClientTickEvent.Post event) -> {
                // The client check against a dedicated server drives its own screens.
                if (System.getenv("BARELYCORE_CONNECT") != null) return;
                OverlayDemo.tick();
                if (OverlayAcceptance.ready()) ShowcaseTour.tick();
            });
        }
    }
}
