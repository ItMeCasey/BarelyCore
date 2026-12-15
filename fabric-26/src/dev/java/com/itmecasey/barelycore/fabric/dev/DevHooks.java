package com.itmecasey.barelycore.fabric.dev;

import com.itmecasey.barelycore.dev.OverlayAcceptance;
import com.itmecasey.barelycore.dev.OverlayDemo;
import com.itmecasey.barelycore.dev.ShowcaseTour;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

/** Development hooks. Only built with -PdevTools. */
public final class DevHooks {
    private DevHooks() {
    }

    public static void install() {
        com.itmecasey.barelycore.dev.ShowcaseTour.defineConfig();
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            // The client check against a dedicated server drives its own screens.
            if (System.getenv("BARELYCORE_CONNECT") != null) return;
            OverlayDemo.tick();
            if (OverlayAcceptance.ready()) ShowcaseTour.tick();
        });
    }
}
