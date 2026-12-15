package com.itmecasey.barelycore.neoforge.platform;

import com.itmecasey.barelycore.internal.Events;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Runs the listeners mods added through the BarelyCore API. Core's constructor installs it once. */
public final class NeoForgeEvents {
    private NeoForgeEvents() {}

    public static void install(IEventBus modBus) {
        modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            for (var entry : Events.TAB_ITEMS) {
                if (entry.tab().equals(event.getTabKey())) entry.items().forEach(item -> event.accept(item.get()));
            }
        });
        NeoForge.EVENT_BUS.addListener((ServerStartedEvent event) ->
                Events.SERVER_STARTED.forEach(listener -> listener.accept(event.getServer())));
        NeoForge.EVENT_BUS.addListener((ServerStoppingEvent event) ->
                Events.SERVER_STOPPING.forEach(listener -> listener.accept(event.getServer())));
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) ->
                Events.SERVER_TICK.forEach(listener -> listener.accept(event.getServer())));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent event) -> {
            if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player) {
                Events.PLAYER_JOIN.forEach(listener -> listener.accept(player));
            }
        });
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent event) -> Events.COMMANDS.forEach(
                listener -> listener.accept(event.getDispatcher(), event.getBuildContext())));
    }
}
