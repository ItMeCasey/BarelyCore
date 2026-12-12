package com.itmecasey.barelycore.fabric;

import com.itmecasey.barelycore.internal.SelfTest;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;

/** Entry point for Barely Core. The library needs no registration. */
public final class BarelyCore implements ModInitializer {
    @Override
    public void onInitialize() {
        if (Boolean.getBoolean("barelycore.selftest")) {
            ServerLifecycleEvents.SERVER_STARTED.register(SelfTest::run);
        }
    }
}
