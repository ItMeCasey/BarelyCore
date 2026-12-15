package com.itmecasey.barelycore.neoforge.dev;

import com.itmecasey.barelycore.dev.ShowcaseTour;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;

/** Development hooks. Only built with -PdevTools. */
public final class DevHooks {
    private DevHooks() {
    }

    public static void install() {
        com.itmecasey.barelycore.dev.ShowcaseTour.defineConfig();
        if (FMLEnvironment.dist == Dist.CLIENT) {
            MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent event) -> {
                if (event.phase == TickEvent.Phase.END) {
                    { com.itmecasey.barelycore.dev.OverlayDemo.tick();
                    if (com.itmecasey.barelycore.dev.OverlayAcceptance.ready()) ShowcaseTour.tick(); }
                }
            });
        }
    }
}
