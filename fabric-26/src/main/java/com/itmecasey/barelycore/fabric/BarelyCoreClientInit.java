package com.itmecasey.barelycore.fabric;

import com.itmecasey.barelycore.fabric.platform.FabricClientPlatform;
import net.fabricmc.api.ClientModInitializer;

public final class BarelyCoreClientInit implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        FabricOverlayHooks.install();
        FabricLooks.install();
        FabricClientPlatform.install();
        com.itmecasey.barelycore.api.client.placement.PlacementPreviews.installClient();
        FabricConfigCommand.install();
        installDevHooks();
    }

    private static void installDevHooks() {
        try {
            Class.forName("com.itmecasey.barelycore.fabric.dev.DevHooks").getMethod("install").invoke(null);
        } catch (ClassNotFoundException absent) {
            // Release builds carry no development tools.
        } catch (ReflectiveOperationException broken) {
            throw new IllegalStateException("Barely Core's development tools failed to start", broken);
        }
    }
}
