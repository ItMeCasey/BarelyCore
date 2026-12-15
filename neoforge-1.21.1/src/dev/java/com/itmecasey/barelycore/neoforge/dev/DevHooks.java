package com.itmecasey.barelycore.neoforge.dev;

import com.itmecasey.barelycore.dev.ShowcaseTour;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Development hooks. Only built with -PdevTools. */
public final class DevHooks {
    private DevHooks() {
    }

    public static void install() {
        com.itmecasey.barelycore.dev.ShowcaseTour.defineConfig();
        if (FMLEnvironment.dist == Dist.CLIENT) {
            NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> {
                com.itmecasey.barelycore.dev.OverlayDemo.tick();
                if (com.itmecasey.barelycore.dev.OverlayAcceptance.ready()) ShowcaseTour.tick();
            });
        }
    }
}
