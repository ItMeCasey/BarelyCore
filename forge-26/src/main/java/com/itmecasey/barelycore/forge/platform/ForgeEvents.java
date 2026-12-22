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
        PlayerEvent.PlayerLoggedOutEvent.BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                Events.PLAYER_LEAVE.forEach(listener -> listener.accept(player));
            }
        });
        net.minecraftforge.event.OnDatapackSyncEvent.BUS.addListener((net.minecraftforge.event.OnDatapackSyncEvent event) -> {
            boolean joined = event.getPlayer() != null;
            event.getPlayers().forEach(player ->
                    Events.DATAPACK_SYNC.forEach(listener -> listener.accept(player, joined)));
        });
        net.minecraftforge.event.AddReloadListenerEvent.BUS.addListener((net.minecraftforge.event.AddReloadListenerEvent event) ->
                Events.RELOAD_LISTENERS.forEach(entry -> event.addListener(entry.listener())));
        net.minecraftforge.event.entity.living.LivingFallEvent.BUS.addListener((net.minecraftforge.event.entity.living.LivingFallEvent event) -> {
            for (var listener : Events.FALL_DAMAGE) {
                if (listener.onFall(event.getEntity(), event.getDistance(), event.getDamageMultiplier())) {
                    return true;
                }
            }
            return false;
        });
        net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock.BUS.addListener(
                (net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock event) -> {
            for (var listener : Events.acting(Events.RIGHT_CLICK_BLOCK)) {
                var result = listener.onRightClick(event.getEntity(), event.getLevel(), event.getHand(), event.getHitVec());
                if (result != net.minecraft.world.InteractionResult.PASS) {
                    event.setCancellationResult(result);
                    return true;
                }
            }
            return false;
        });
        net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickItem.BUS.addListener(
                (net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickItem event) -> {
            for (var listener : Events.RIGHT_CLICK_ITEM) {
                var result = listener.onRightClick(event.getEntity(), event.getLevel(), event.getHand());
                if (result != net.minecraft.world.InteractionResult.PASS) {
                    event.setCancellationResult(result);
                    return true;
                }
            }
            return false;
        });
        net.minecraftforge.event.entity.player.EntityItemPickupEvent.BUS.addListener(
                (net.minecraftforge.event.entity.player.EntityItemPickupEvent event) -> {
            if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player) {
                for (var listener : Events.ITEM_PICKUP) {
                    if (listener.onPickup(player, event.getItem())) {
                        return true;
                    }
                }
            }
            return false;
        });
        net.minecraftforge.event.entity.player.AttackEntityEvent.BUS.addListener(
                (net.minecraftforge.event.entity.player.AttackEntityEvent event) -> {
            for (var listener : Events.ATTACK_ENTITY) {
                if (listener.onAttack(event.getEntity(), event.getTarget())) {
                    return true;
                }
            }
            return false;
        });
        net.minecraftforge.event.level.BlockEvent.BreakEvent.BUS.addListener(
                (net.minecraftforge.event.level.BlockEvent.BreakEvent event) -> {
            if (!(event.getLevel() instanceof net.minecraft.world.level.Level level)) return false;
            for (var listener : Events.BLOCK_BREAK) {
                if (listener.onBreak(level, event.getPlayer(), event.getPos(), event.getState())) {
                    // Forge looks at the result here, not at whether the event was cancelled.
                    event.setResult(net.minecraftforge.common.util.Result.DENY);
                    return true;
                }
            }
            return false;
        });
        net.minecraftforge.event.level.BlockEvent.BreakEvent.BUS.addListener(net.minecraftforge.eventbus.api.listener.Priority.LOW,
                (net.minecraftforge.event.level.BlockEvent.BreakEvent event) -> {
            if (!(event.getLevel() instanceof net.minecraft.world.level.Level level)) return false;
            for (var listener : Events.acting(Events.BLOCK_BREAK_LATE)) {
                if (listener.onBreak(level, event.getPlayer(), event.getPos(), event.getState())) {
                    // Forge looks at the result here, not at whether the event was cancelled.
                    event.setResult(net.minecraftforge.common.util.Result.DENY);
                    return true;
                }
            }
            return false;
        });
        net.minecraftforge.event.level.ChunkEvent.Load.BUS.addListener((net.minecraftforge.event.level.ChunkEvent.Load event) -> {
            if (event.getLevel() instanceof net.minecraft.server.level.ServerLevel level
                    && event.getChunk() instanceof net.minecraft.world.level.chunk.LevelChunk chunk) {
                Events.CHUNK_LOADED.forEach(listener -> listener.accept(level, chunk));
            }
        });
        net.minecraftforge.event.entity.living.LivingDeathEvent.BUS.addListener(
                (net.minecraftforge.event.entity.living.LivingDeathEvent event) ->
                Events.LIVING_DEATH.forEach(listener -> listener.accept(event.getEntity(), event.getSource())));
        PlayerEvent.ItemPickupEvent.BUS.addListener((PlayerEvent.ItemPickupEvent event) -> {
            if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player) {
                if (!event.getStack().isEmpty()) {
                    Events.ITEM_PICKED_UP.forEach(listener -> listener.accept(player, event.getStack().copy()));
                }
            }
        });
        PlayerEvent.ItemCraftedEvent.BUS.addListener((PlayerEvent.ItemCraftedEvent event) -> {
            if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player && !event.getCrafting().isEmpty()) {
                Events.ITEM_CRAFTED.forEach(listener -> listener.accept(player, event.getCrafting()));
            }
        });
        PlayerEvent.ItemSmeltedEvent.BUS.addListener((PlayerEvent.ItemSmeltedEvent event) -> {
            if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player && !event.getSmelting().isEmpty()) {
                Events.ITEM_CRAFTED.forEach(listener -> listener.accept(player, event.getSmelting()));
            }
        });
        net.minecraftforge.event.entity.player.AdvancementEvent.AdvancementEarnEvent.BUS.addListener((net.minecraftforge.event.entity.player.AdvancementEvent.AdvancementEarnEvent event) -> {
            if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player) {
                Events.ADVANCEMENT.forEach(listener -> listener.accept(player, event.getAdvancement().id()));
            }
        });
        PlayerEvent.PlayerRespawnEvent.BUS.addListener((PlayerEvent.PlayerRespawnEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                Events.PLAYER_RESPAWN.forEach(listener -> listener.accept(player, event.isEndConquered()));
            }
        });
        PlayerEvent.PlayerChangedDimensionEvent.BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                Events.PLAYER_CHANGE_DIMENSION.forEach(listener -> listener.accept(player));
            }
        });
        RegisterCommandsEvent.BUS.addListener((RegisterCommandsEvent event) -> Events.COMMANDS.forEach(
                listener -> listener.accept(event.getDispatcher(), event.getBuildContext())));
    }
}
