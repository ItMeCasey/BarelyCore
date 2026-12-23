package com.itmecasey.barelycore.forge.platform;

import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.common.MinecraftForge;
import com.itmecasey.barelycore.internal.Events;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;

/** Runs the listeners mods added through the BarelyCore API. Core's constructor installs it once. */
public final class ForgeEvents {
    private ForgeEvents() {}

    public static void install(IEventBus modBus) {
        modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            for (var entry : Events.TAB_ITEMS) {
                if (entry.tab().equals(event.getTabKey())) entry.items().forEach(item -> event.accept(item.get()));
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
        MinecraftForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                Events.PLAYER_LEAVE.forEach(listener -> listener.accept(player));
            }
        });
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.OnDatapackSyncEvent event) -> {
            var target = event.getPlayer();
            if (target != null) {
                Events.DATAPACK_SYNC.forEach(listener -> listener.accept(target, true));
            } else {
                event.getPlayerList().getPlayers().forEach(player ->
                        Events.DATAPACK_SYNC.forEach(listener -> listener.accept(player, false)));
            }
        });
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.AddReloadListenerEvent event) ->
                Events.RELOAD_LISTENERS.forEach(entry -> event.addListener(entry.listener())));
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.entity.living.LivingFallEvent event) -> {
            for (var listener : Events.FALL_DAMAGE) {
                if (listener.onFall(event.getEntity(), event.getDistance(), event.getDamageMultiplier())) {
                    event.setCanceled(true);
                    break;
                }
            }
        });
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock event) -> {
            for (var listener : Events.acting(Events.RIGHT_CLICK_BLOCK)) {
                var result = listener.onRightClick(event.getEntity(), event.getLevel(), event.getHand(), event.getHitVec());
                if (result != net.minecraft.world.InteractionResult.PASS) {
                    event.setCancellationResult(result);
                    event.setCanceled(true);
                    break;
                }
            }
        });
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickItem event) -> {
            for (var listener : Events.RIGHT_CLICK_ITEM) {
                var result = listener.onRightClick(event.getEntity(), event.getLevel(), event.getHand());
                if (result != net.minecraft.world.InteractionResult.PASS) {
                    event.setCancellationResult(result);
                    event.setCanceled(true);
                    break;
                }
            }
        });
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.entity.player.EntityItemPickupEvent event) -> {
            if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player) {
                for (var listener : Events.ITEM_PICKUP) {
                    if (listener.onPickup(player, event.getItem())) {
                        event.setCanceled(true);
                        break;
                    }
                }
            }
        });
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.entity.player.AttackEntityEvent event) -> {
            for (var listener : Events.ATTACK_ENTITY) {
                if (listener.onAttack(event.getEntity(), event.getTarget())) {
                    event.setCanceled(true);
                    break;
                }
            }
        });
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.level.BlockEvent.BreakEvent event) -> {
            if (!(event.getLevel() instanceof net.minecraft.world.level.Level level)) return;
            for (var listener : Events.BLOCK_BREAK) {
                if (listener.onBreak(level, event.getPlayer(), event.getPos(), event.getState())) {
                    event.setCanceled(true);
                    break;
                }
            }
        });
        MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.LOW, (net.minecraftforge.event.level.BlockEvent.BreakEvent event) -> {
            if (!(event.getLevel() instanceof net.minecraft.world.level.Level level)) return;
            for (var listener : Events.acting(Events.BLOCK_BREAK_LATE)) {
                if (listener.onBreak(level, event.getPlayer(), event.getPos(), event.getState())) {
                    event.setCanceled(true);
                    break;
                }
            }
        });
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.level.ChunkEvent.Load event) -> {
            if (event.getLevel() instanceof net.minecraft.server.level.ServerLevel level
                    && event.getChunk() instanceof net.minecraft.world.level.chunk.LevelChunk chunk) {
                Events.CHUNK_LOADED.forEach(listener -> listener.accept(level, chunk));
            }
        });
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.entity.living.LivingDeathEvent event) ->
                Events.LIVING_DEATH.forEach(listener -> listener.accept(event.getEntity(), event.getSource())));
        MinecraftForge.EVENT_BUS.addListener((PlayerEvent.ItemPickupEvent event) -> {
            if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player) {
                if (!event.getStack().isEmpty()) {
                    Events.ITEM_PICKED_UP.forEach(listener -> listener.accept(player, event.getStack().copy()));
                }
            }
        });
        MinecraftForge.EVENT_BUS.addListener((PlayerEvent.ItemCraftedEvent event) -> {
            if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player && !event.getCrafting().isEmpty()) {
                Events.ITEM_CRAFTED.forEach(listener -> listener.accept(player, event.getCrafting()));
            }
        });
        MinecraftForge.EVENT_BUS.addListener((PlayerEvent.ItemSmeltedEvent event) -> {
            if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player && !event.getSmelting().isEmpty()) {
                Events.ITEM_CRAFTED.forEach(listener -> listener.accept(player, event.getSmelting()));
            }
        });
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.entity.player.AdvancementEvent.AdvancementEarnEvent event) -> {
            if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player) {
                Events.ADVANCEMENT.forEach(listener -> listener.accept(player, event.getAdvancement().getId()));
            }
        });
        MinecraftForge.EVENT_BUS.addListener((PlayerEvent.PlayerRespawnEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                Events.PLAYER_RESPAWN.forEach(listener -> listener.accept(player, event.isEndConquered()));
            }
        });
        MinecraftForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                Events.PLAYER_CHANGE_DIMENSION.forEach(listener -> listener.accept(player));
            }
        });
        MinecraftForge.EVENT_BUS.addListener((RegisterCommandsEvent event) -> Events.COMMANDS.forEach(
                listener -> listener.accept(event.getDispatcher(), event.getBuildContext())));
    }
}
