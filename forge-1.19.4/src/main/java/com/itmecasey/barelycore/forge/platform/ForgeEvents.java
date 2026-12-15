package com.itmecasey.barelycore.forge.platform;

import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.common.MinecraftForge;
import com.itmecasey.barelycore.internal.Events;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;

/** Runs the listeners mods added through the BarelyCore API. Core's constructor installs it once. */
public final class ForgeEvents {
    private ForgeEvents() {}

    public static void install(IEventBus modBus) {
        modBus.addListener((net.minecraftforge.event.CreativeModeTabEvent.BuildContents event) -> {
            for (var entry : Events.TAB_ITEMS) {
                if (entry.tab().equals(net.minecraftforge.common.CreativeModeTabRegistry.getName(event.getTab()))) entry.items().forEach(item -> event.accept(item.get()));
            }
        });
        MinecraftForge.EVENT_BUS.addListener((ServerStartedEvent event) ->
                Events.SERVER_STARTED.forEach(listener -> listener.accept(event.getServer())));
        MinecraftForge.EVENT_BUS.addListener((ServerStoppingEvent event) ->
                Events.SERVER_STOPPING.forEach(listener -> listener.accept(event.getServer())));
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ServerTickEvent event) -> {
            if (event.phase == TickEvent.Phase.END) Events.SERVER_TICK.forEach(listener -> listener.accept(event.getServer()));
        });
        MinecraftForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                Events.PLAYER_JOIN.forEach(listener -> listener.accept(player));
            }
        });
        MinecraftForge.EVENT_BUS.addListener((RegisterCommandsEvent event) -> Events.COMMANDS.forEach(
                listener -> listener.accept(event.getDispatcher(), event.getBuildContext())));
    }
}
