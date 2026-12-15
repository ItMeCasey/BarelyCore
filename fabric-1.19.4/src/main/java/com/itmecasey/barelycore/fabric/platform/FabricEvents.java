package com.itmecasey.barelycore.fabric.platform;

import com.itmecasey.barelycore.internal.Events;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.registries.BuiltInRegistries;

/** Runs the listeners mods added through the BarelyCore API. */
public final class FabricEvents {
    private FabricEvents() {}

    public static void install() {
        ServerLifecycleEvents.SERVER_STARTED.register(server ->
                Events.SERVER_STARTED.forEach(listener -> listener.accept(server)));
        ServerLifecycleEvents.SERVER_STOPPING.register(server ->
                Events.SERVER_STOPPING.forEach(listener -> listener.accept(server)));
        ServerTickEvents.END_SERVER_TICK.register(server ->
                Events.SERVER_TICK.forEach(listener -> listener.accept(server)));
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
                Events.PLAYER_JOIN.forEach(listener -> listener.accept(handler.getPlayer())));
        CommandRegistrationCallback.EVENT.register((dispatcher, context, environment) ->
                Events.COMMANDS.forEach(listener -> listener.accept(dispatcher, context)));
        ItemGroupEvents.MODIFY_ENTRIES_ALL.register((tab, output) -> {
            var key = ((net.fabricmc.fabric.api.itemgroup.v1.IdentifiableItemGroup) (Object) tab).getId();
            for (var entry : Events.TAB_ITEMS) {
                if (entry.tab().equals(key)) entry.items().forEach(item -> output.accept(item.get()));
            }
        });
        FabricConfigs.install();
    }
}
