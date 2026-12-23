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
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents.CHUNK_LOAD.register((level, chunk) ->
                Events.CHUNK_LOADED.forEach(listener -> listener.accept(level, chunk)));
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
                Events.PLAYER_JOIN.forEach(listener -> listener.accept(handler.getPlayer())));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                Events.PLAYER_LEAVE.forEach(listener -> listener.accept(handler.getPlayer())));
        ServerLifecycleEvents.SYNC_DATA_PACK_CONTENTS.register((player, joined) ->
                Events.DATAPACK_SYNC.forEach(listener -> listener.accept(player, joined)));
        net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (!source.is(net.minecraft.tags.DamageTypeTags.IS_FALL)) return true;
            for (var listener : Events.FALL_DAMAGE) {
                if (listener.onFall(entity, entity.fallDistance, 1.0F)) return false;
            }
            return true;
        });
        net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            for (var listener : Events.acting(Events.RIGHT_CLICK_BLOCK)) {
                var result = listener.onRightClick(player, level, hand, hit);
                if (result != net.minecraft.world.InteractionResult.PASS) return result;
            }
            return net.minecraft.world.InteractionResult.PASS;
        });
        net.fabricmc.fabric.api.event.player.UseItemCallback.EVENT.register((player, level, hand) -> {
            var stack = player.getItemInHand(hand);
            for (var listener : Events.RIGHT_CLICK_ITEM) {
                var result = listener.onRightClick(player, level, hand);
                if (result != net.minecraft.world.InteractionResult.PASS) {
                    return new net.minecraft.world.InteractionResultHolder<>(result, stack);
                }
            }
            return net.minecraft.world.InteractionResultHolder.pass(stack);
        });
        net.fabricmc.fabric.api.event.player.AttackEntityCallback.EVENT.register((player, level, hand, target, hit) -> {
            for (var listener : Events.ATTACK_ENTITY) {
                if (listener.onAttack(player, target)) return net.minecraft.world.InteractionResult.FAIL;
            }
            return net.minecraft.world.InteractionResult.PASS;
        });
        net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, be) -> {
            for (var listener : Events.BLOCK_BREAK) {
                if (listener.onBreak(level, player, pos, state)) return false;
            }
            return true;
        });
        var late = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("barelycore", "late");
        net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.BEFORE.addPhaseOrdering(
                net.fabricmc.fabric.api.event.Event.DEFAULT_PHASE, late);
        net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.BEFORE.register(late, (level, player, pos, state, be) -> {
            for (var listener : Events.acting(Events.BLOCK_BREAK_LATE)) {
                if (listener.onBreak(level, player, pos, state)) return false;
            }
            return true;
        });
        net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) ->
                Events.LIVING_DEATH.forEach(listener -> listener.accept(entity, source)));
        net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) ->
                Events.PLAYER_RESPAWN.forEach(listener -> listener.accept(newPlayer, alive)));
        net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register(
                (player, origin, destination) ->
                        Events.PLAYER_CHANGE_DIMENSION.forEach(listener -> listener.accept(player)));
        CommandRegistrationCallback.EVENT.register((dispatcher, context, environment) ->
                Events.COMMANDS.forEach(listener -> listener.accept(dispatcher, context)));
        ItemGroupEvents.MODIFY_ENTRIES_ALL.register((tab, output) -> {
            var key = BuiltInRegistries.CREATIVE_MODE_TAB.getResourceKey(tab).orElse(null);
            for (var entry : Events.TAB_ITEMS) {
                if (entry.tab().equals(key)) entry.items().forEach(item -> output.accept(item.get()));
            }
        });
        FabricConfigs.install();
    }
}
