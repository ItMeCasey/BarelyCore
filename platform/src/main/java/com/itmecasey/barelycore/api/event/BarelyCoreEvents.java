package com.itmecasey.barelycore.api.event;

import com.itmecasey.barelycore.internal.Events;
import com.itmecasey.barelycore.internal.platform.Platform;
import com.mojang.brigadier.CommandDispatcher;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Server events every mod needs, the same on every loader. Add listeners while the mod is being constructed; they stay
 * for the life of the game. Client ticks are on {@code BarelyCoreClient}.
 */
public final class BarelyCoreEvents {
    private BarelyCoreEvents() {}

    public static void serverStarted(Consumer<MinecraftServer> listener) {
        Events.SERVER_STARTED.add(Objects.requireNonNull(listener, "listener"));
    }

    public static void serverStopping(Consumer<MinecraftServer> listener) {
        Events.SERVER_STOPPING.add(Objects.requireNonNull(listener, "listener"));
    }

    /** Runs at the end of every server tick. */
    public static void serverTick(Consumer<MinecraftServer> listener) {
        Events.SERVER_TICK.add(Objects.requireNonNull(listener, "listener"));
    }

    /**
     * Runs when a chunk of a server level has loaded. The level is still busy with it, so do not change blocks here: remember
     * what to do and do it on the next {@link #serverTick}.
     */
    public static void chunkLoaded(BiConsumer<net.minecraft.server.level.ServerLevel, net.minecraft.world.level.chunk.LevelChunk> listener) {
        Events.CHUNK_LOADED.add(Objects.requireNonNull(listener, "listener"));
    }

    public static void playerJoin(Consumer<ServerPlayer> listener) {
        Events.PLAYER_JOIN.add(Objects.requireNonNull(listener, "listener"));
    }

    /** Runs when a player disconnects from the server. */
    public static void playerLeave(Consumer<ServerPlayer> listener) {
        Events.PLAYER_LEAVE.add(Objects.requireNonNull(listener, "listener"));
    }

    /** Runs when datapack contents are synced to a player ({@code joined} is {@code true} on login, {@code false} on {@code /reload}). */
    public static void datapackSync(BiConsumer<ServerPlayer, Boolean> listener) {
        Events.DATAPACK_SYNC.add(Objects.requireNonNull(listener, "listener"));
    }

    /** Convenience overload running on both player join and {@code /reload}. */
    public static void datapackSync(Consumer<ServerPlayer> listener) {
        Objects.requireNonNull(listener, "listener");
        Events.DATAPACK_SYNC.add((player, joined) -> listener.accept(player));
    }

    /** Registers a server datapack reload listener under {@code id}. */
    public static void reloadListener(Identifier id, PreparableReloadListener listener) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(listener, "listener");
        Events.RELOAD_LISTENERS.add(new Events.ReloadListenerEntry(id, listener));
        Platform.get().reloadListener(id, listener);
    }

    /** Runs when a living entity takes fall damage; return {@code true} to cancel the fall damage. */
    @FunctionalInterface
    public interface FallDamageListener {
        boolean onFall(LivingEntity entity, double distance, float damageMultiplier);
    }

    /** Registers a fall damage listener; returning {@code true} cancels the fall damage. */
    public static void fallDamage(FallDamageListener listener) {
        Events.FALL_DAMAGE.add(Objects.requireNonNull(listener, "listener"));
    }

    /** Handles right-clicking a block. Return {@link InteractionResult#PASS} to let other handlers and vanilla run. */
    @FunctionalInterface
    public interface RightClickBlockListener {
        InteractionResult onRightClick(Player player, Level level, InteractionHand hand, BlockHitResult hit);
    }

    public static void rightClickBlock(RightClickBlockListener listener) {
        Events.RIGHT_CLICK_BLOCK.add(Objects.requireNonNull(listener, "listener"));
    }

    /** Handles right-clicking with an item in air. Return {@link InteractionResult#PASS} to let others run. */
    @FunctionalInterface
    public interface RightClickItemListener {
        InteractionResult onRightClick(Player player, Level level, InteractionHand hand);
    }

    public static void rightClickItem(RightClickItemListener listener) {
        Events.RIGHT_CLICK_ITEM.add(Objects.requireNonNull(listener, "listener"));
    }

    /** Handles block breaking; return {@code true} to cancel breaking. */
    @FunctionalInterface
    public interface BlockBreakListener {
        boolean onBreak(Level level, Player player, BlockPos pos, BlockState state);
    }

    public static void blockBreak(BlockBreakListener listener) {
        Events.BLOCK_BREAK.add(Objects.requireNonNull(listener, "listener"));
    }

    /**
     * Like {@link #blockBreak}, but runs after other mods' listeners, and not at all when one of them cancelled the break.
     * For a tool that replaces the break with its own, so that claim checks and vein miners see the original first.
     */
    public static void blockBreakLate(BlockBreakListener listener) {
        Events.BLOCK_BREAK_LATE.add(Objects.requireNonNull(listener, "listener"));
    }

    /** Handles a player hitting an entity; return {@code true} to cancel the attack. */
    @FunctionalInterface
    public interface AttackEntityListener {
        boolean onAttack(Player player, Entity target);
    }

    public static void attackEntity(AttackEntityListener listener) {
        Events.ATTACK_ENTITY.add(Objects.requireNonNull(listener, "listener"));
    }

    /**
     * Runs on the server when a player is about to pick an item up off the ground; return {@code true} to stop the
     * pickup. A listener may discard the item entity.
     */
    @FunctionalInterface
    public interface ItemPickupListener {
        boolean onPickup(ServerPlayer player, ItemEntity item);
    }

    public static void itemPickup(ItemPickupListener listener) {
        Events.ITEM_PICKUP.add(Objects.requireNonNull(listener, "listener"));
    }

    /**
     * Runs after a player picked an item up, with a copy of what went into the inventory. The game does not report a
     * pickup that left part of the stack on the ground for want of room.
     */
    public static void itemPickedUp(BiConsumer<ServerPlayer, net.minecraft.world.item.ItemStack> listener) {
        Events.ITEM_PICKED_UP.add(Objects.requireNonNull(listener, "listener"));
    }

    /** Runs when a player takes the result of a crafting grid or a furnace. The stack is what was made; do not change it. */
    public static void itemCrafted(BiConsumer<ServerPlayer, net.minecraft.world.item.ItemStack> listener) {
        Events.ITEM_CRAFTED.add(Objects.requireNonNull(listener, "listener"));
    }

    /** Runs when a player completes an advancement, with the advancement's id. Some loaders do not report ones without a display, such as recipe unlocks. */
    public static void advancementEarned(BiConsumer<ServerPlayer, net.minecraft.resources.Identifier> listener) {
        Events.ADVANCEMENT.add(Objects.requireNonNull(listener, "listener"));
    }

    /** Runs after a living entity dies. */
    public static void livingDeath(BiConsumer<LivingEntity, DamageSource> listener) {
        Events.LIVING_DEATH.add(Objects.requireNonNull(listener, "listener"));
    }

    /** Runs after a player respawns ({@code endConquered} is {@code true} when leaving the End). */
    public static void playerRespawn(BiConsumer<ServerPlayer, Boolean> listener) {
        Events.PLAYER_RESPAWN.add(Objects.requireNonNull(listener, "listener"));
    }

    /** Runs after a player changes dimensions. */
    public static void playerChangeDimension(Consumer<ServerPlayer> listener) {
        Events.PLAYER_CHANGE_DIMENSION.add(Objects.requireNonNull(listener, "listener"));
    }

    /** Adds commands each time the server builds its command tree, including after a reload. */
    public static void commands(BiConsumer<CommandDispatcher<CommandSourceStack>, CommandBuildContext> listener) {
        Events.COMMANDS.add(Objects.requireNonNull(listener, "listener"));
    }
}
