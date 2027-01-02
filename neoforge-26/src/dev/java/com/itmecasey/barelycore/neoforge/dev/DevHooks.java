package com.itmecasey.barelycore.neoforge.dev;

import com.itmecasey.barelycore.dev.ShowcaseTour;
import com.itmecasey.barelycore.dev.OverlayAcceptance;
import com.itmecasey.barelycore.dev.OverlayDemo;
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
        TooltipDemo.install();
        if (FMLEnvironment.getDist() == Dist.CLIENT) {
            NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> {
                if (System.getenv("BARELYCORE_CONNECT") != null) return;
                if ("config-layout".equals(System.getenv("BARELYCORE_SHOTS"))) {
                    com.itmecasey.barelycore.dev.LayoutTour.tick();
                    return;
                }
                OverlayDemo.tick();
                com.itmecasey.barelycore.dev.LivePreview.tick();
                if (OverlayAcceptance.ready()) ShowcaseTour.tick();
            });
        }
    }
}
