package com.itmecasey.barelycore.fixture;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;

public final class FabricFixtureClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ItemTooltipCallback.EVENT.register((stack, context, type, lines) -> FixtureClient.tooltip(stack, lines::add));
        ClientTickEvents.END_CLIENT_TICK.register(FixtureClient::tick);
    }
}
