package com.itmecasey.barelycore.neoforge;

import com.itmecasey.barelycore.internal.SelfTest;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.server.ServerStartedEvent;
import org.slf4j.LoggerFactory;

/** Entry point for Barely Core. The library needs no registration; this only starts the development tools. */
@Mod("barelycore")
public final class BarelyCore {
    public BarelyCore() {
        if (Boolean.getBoolean("barelycore.selftest")) {
            MinecraftForge.EVENT_BUS.addListener((ServerStartedEvent event) -> SelfTest.run(event.getServer()));
        }
        if (Boolean.getBoolean("barelycore.dev")) {
            try {
                Class.forName("com.itmecasey.barelycore.neoforge.dev.DevHooks").getMethod("install").invoke(null);
            } catch (ReflectiveOperationException e) {
                LoggerFactory.getLogger("barelycore").warn("This build has no development tools", e);
            }
        }
    }
}
