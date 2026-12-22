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
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> {
            if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player) {
                Events.PLAYER_LEAVE.forEach(listener -> listener.accept(player));
            }
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.OnDatapackSyncEvent event) -> {
            boolean joined = event.getPlayer() != null;
            event.getRelevantPlayers().forEach(player ->
                    Events.DATAPACK_SYNC.forEach(listener -> listener.accept(player, joined)));
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.AddServerReloadListenersEvent event) ->
                Events.RELOAD_LISTENERS.forEach(entry -> event.addListener(entry.id(), entry.listener())));
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.living.LivingFallEvent event) -> {
            for (var listener : Events.FALL_DAMAGE) {
                if (listener.onFall(event.getEntity(), event.getDistance(), event.getDamageMultiplier())) {
                    event.setCanceled(true);
                    break;
                }
            }
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock event) -> {
            for (var listener : Events.acting(Events.RIGHT_CLICK_BLOCK)) {
                var result = listener.onRightClick(event.getEntity(), event.getLevel(), event.getHand(), event.getHitVec());
                if (result != net.minecraft.world.InteractionResult.PASS) {
                    event.setCancellationResult(result);
                    event.setCanceled(true);
                    break;
                }
            }
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickItem event) -> {
            for (var listener : Events.RIGHT_CLICK_ITEM) {
                var result = listener.onRightClick(event.getEntity(), event.getLevel(), event.getHand());
                if (result != net.minecraft.world.InteractionResult.PASS) {
                    event.setCancellationResult(result);
                    event.setCanceled(true);
                    break;
                }
            }
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent.Pre event) -> {
            if (event.getPlayer() instanceof net.minecraft.server.level.ServerPlayer player) {
                for (var listener : Events.ITEM_PICKUP) {
                    if (listener.onPickup(player, event.getItemEntity())) {
                        event.setCanPickup(net.minecraft.util.TriState.FALSE);
                        break;
                    }
                }
            }
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.AttackEntityEvent event) -> {
            for (var listener : Events.ATTACK_ENTITY) {
                if (listener.onAttack(event.getEntity(), event.getTarget())) {
                    event.setCanceled(true);
                    break;
                }
            }
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.level.block.BreakBlockEvent event) -> {
            if (!(event.getLevel() instanceof net.minecraft.world.level.Level level)) return;
            for (var listener : Events.BLOCK_BREAK) {
                if (listener.onBreak(level, event.getPlayer(), event.getPos(), event.getState())) {
                    event.setCanceled(true);
                    break;
                }
            }
        });
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOW, (net.neoforged.neoforge.event.level.block.BreakBlockEvent event) -> {
            if (!(event.getLevel() instanceof net.minecraft.world.level.Level level)) return;
            for (var listener : Events.acting(Events.BLOCK_BREAK_LATE)) {
                if (listener.onBreak(level, event.getPlayer(), event.getPos(), event.getState())) {
                    event.setCanceled(true);
                    break;
                }
            }
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.level.ChunkEvent.Load event) -> {
            if (event.getLevel() instanceof net.minecraft.server.level.ServerLevel level
                    && event.getChunk() instanceof net.minecraft.world.level.chunk.LevelChunk chunk) {
                Events.CHUNK_LOADED.forEach(listener -> listener.accept(level, chunk));
            }
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.living.LivingDeathEvent event) ->
                Events.LIVING_DEATH.forEach(listener -> listener.accept(event.getEntity(), event.getSource())));
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent.Post event) -> {
            if (event.getPlayer() instanceof net.minecraft.server.level.ServerPlayer player) {
                var before = event.getOriginalStack();
                int taken = before.getCount() - event.getCurrentStack().getCount();
                if (taken > 0) {
                    Events.ITEM_PICKED_UP.forEach(listener -> listener.accept(player, before.copyWithCount(taken)));
                }
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.ItemCraftedEvent event) -> {
            if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player && !event.getCrafting().isEmpty()) {
                Events.ITEM_CRAFTED.forEach(listener -> listener.accept(player, event.getCrafting()));
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.ItemSmeltedEvent event) -> {
            if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player && !event.getSmelting().isEmpty()) {
                Events.ITEM_CRAFTED.forEach(listener -> listener.accept(player, event.getSmelting()));
            }
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.AdvancementEvent.AdvancementEarnEvent event) -> {
            if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player) {
                Events.ADVANCEMENT.forEach(listener -> listener.accept(player, event.getAdvancement().id()));
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerRespawnEvent event) -> {
            if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player) {
                Events.PLAYER_RESPAWN.forEach(listener -> listener.accept(player, event.isEndConquered()));
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent event) -> {
            if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player) {
                Events.PLAYER_CHANGE_DIMENSION.forEach(listener -> listener.accept(player));
            }
        });
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent event) -> Events.COMMANDS.forEach(
                listener -> listener.accept(event.getDispatcher(), event.getBuildContext())));
    }
}
