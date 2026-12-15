package com.itmecasey.barelycore.forge.platform;

import com.itmecasey.barelycore.internal.Events;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.bus.BusGroup;

/** Runs the listeners mods added through the BarelyCore API. Core's constructor installs it once. */
public final class ForgeEvents {
    private ForgeEvents() {}

    public static void install(BusGroup modBus) {
        BuildCreativeModeTabContentsEvent.BUS.addListener((BuildCreativeModeTabContentsEvent event) -> {
            for (var entry : Events.TAB_ITEMS) {
                if (entry.tab().equals(event.getTabKey())) entry.items().forEach(item -> event.accept(item.get()));
            }
        });
        ServerStartedEvent.BUS.addListener((ServerStartedEvent event) ->
                Events.SERVER_STARTED.forEach(listener -> listener.accept(event.getServer())));
        ServerStoppingEvent.BUS.addListener((ServerStoppingEvent event) ->
                Events.SERVER_STOPPING.forEach(listener -> listener.accept(event.getServer())));
        TickEvent.ServerTickEvent.Post.BUS.addListener((TickEvent.ServerTickEvent.Post event) ->
                Events.SERVER_TICK.forEach(listener -> listener.accept(event.server())));
        PlayerEvent.PlayerLoggedInEvent.BUS.addListener((PlayerEvent.PlayerLoggedInEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                Events.PLAYER_JOIN.forEach(listener -> listener.accept(player));
            }
        });
        RegisterCommandsEvent.BUS.addListener((RegisterCommandsEvent event) -> Events.COMMANDS.forEach(
                listener -> listener.accept(event.getDispatcher(), event.getBuildContext())));
    }
}
