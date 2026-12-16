package com.itmecasey.barelycore.neoforge.platform;

import com.itmecasey.barelycore.internal.AppearanceEntry;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;

/** Adds Core's GUI appearance button to Minecraft's Video Settings. */
@EventBusSubscriber(modid = "barelycore", value = Dist.CLIENT)
final class NeoForgeAppearance {
    private NeoForgeAppearance() {}

    @SubscribeEvent
    static void screenBuilt(ScreenEvent.Init.Post event) {
        var button = AppearanceEntry.buttonFor(event.getScreen());
        if (button != null) event.addListener(button);
    }
}
