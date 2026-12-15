package com.itmecasey.barelycore.neoforge.platform;

import com.itmecasey.barelycore.internal.Events;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Runs what mods ask to run at the end of every client tick. */
@EventBusSubscriber(modid = "barelycore", value = Dist.CLIENT)
public final class NeoForgeClientTicks {
    private NeoForgeClientTicks() {
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        Events.CLIENT_TICK.forEach(listener -> listener.accept(Minecraft.getInstance()));
    }
}
