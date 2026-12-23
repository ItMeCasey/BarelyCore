package com.itmecasey.barelycore.internal;

import com.itmecasey.barelycore.api.event.BarelyCoreEvents;
import com.mojang.brigadier.CommandDispatcher;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.level.ItemLike;

/** The listeners mods have added; each loader layer runs them from its own events. */
public final class Events {
    public record TabItems(ResourceKey<CreativeModeTab> tab, List<Supplier<? extends ItemLike>> items) {}
    public record ReloadListenerEntry(ResourceLocation id, PreparableReloadListener listener) {}

    public static final List<Consumer<MinecraftServer>> SERVER_STARTED = new CopyOnWriteArrayList<>();
    public static final List<Consumer<MinecraftServer>> SERVER_STOPPING = new CopyOnWriteArrayList<>();
    public static final List<Consumer<MinecraftServer>> SERVER_TICK = new CopyOnWriteArrayList<>();
    public static final List<BiConsumer<net.minecraft.server.level.ServerLevel, net.minecraft.world.level.chunk.LevelChunk>> CHUNK_LOADED =
            new CopyOnWriteArrayList<>();
    public static final List<Consumer<ServerPlayer>> PLAYER_JOIN = new CopyOnWriteArrayList<>();
    public static final List<Consumer<ServerPlayer>> PLAYER_LEAVE = new CopyOnWriteArrayList<>();
    public static final List<BiConsumer<ServerPlayer, Boolean>> DATAPACK_SYNC = new CopyOnWriteArrayList<>();
    public static final List<ReloadListenerEntry> RELOAD_LISTENERS = new CopyOnWriteArrayList<>();
    public static final List<BarelyCoreEvents.FallDamageListener> FALL_DAMAGE = new CopyOnWriteArrayList<>();
    public static final List<BarelyCoreEvents.RightClickBlockListener> RIGHT_CLICK_BLOCK = new CopyOnWriteArrayList<>();
    public static final List<BarelyCoreEvents.RightClickItemListener> RIGHT_CLICK_ITEM = new CopyOnWriteArrayList<>();
    public static final List<BarelyCoreEvents.BlockBreakListener> BLOCK_BREAK = new CopyOnWriteArrayList<>();
    public static final List<BarelyCoreEvents.BlockBreakListener> BLOCK_BREAK_LATE = new CopyOnWriteArrayList<>();
    public static final List<BiConsumer<LivingEntity, DamageSource>> LIVING_DEATH = new CopyOnWriteArrayList<>();
    public static final List<BarelyCoreEvents.AttackEntityListener> ATTACK_ENTITY = new CopyOnWriteArrayList<>();
    public static final List<BarelyCoreEvents.ItemPickupListener> ITEM_PICKUP = new CopyOnWriteArrayList<>();
    public static final List<BiConsumer<ServerPlayer, net.minecraft.world.item.ItemStack>> ITEM_PICKED_UP = new CopyOnWriteArrayList<>();
    public static final List<BiConsumer<ServerPlayer, net.minecraft.world.item.ItemStack>> ITEM_CRAFTED = new CopyOnWriteArrayList<>();
    public static final List<BiConsumer<ServerPlayer, net.minecraft.resources.ResourceLocation>> ADVANCEMENT = new CopyOnWriteArrayList<>();
    public static final List<BiConsumer<ServerPlayer, Boolean>> PLAYER_RESPAWN = new CopyOnWriteArrayList<>();
    public static final List<Consumer<ServerPlayer>> PLAYER_CHANGE_DIMENSION = new CopyOnWriteArrayList<>();
    public static final List<BiConsumer<CommandDispatcher<CommandSourceStack>, CommandBuildContext>> COMMANDS =
            new CopyOnWriteArrayList<>();
    public static final List<TabItems> TAB_ITEMS = new CopyOnWriteArrayList<>();
    /** Client listeners, typed loosely so a server never loads the client class. */
    public static final List<Consumer<Object>> CLIENT_TICK = new CopyOnWriteArrayList<>();
    public static final List<Runnable> CLIENT_JOIN = new CopyOnWriteArrayList<>();
    public static final List<Runnable> CLIENT_LEAVE = new CopyOnWriteArrayList<>();
    public static final List<Consumer<net.minecraft.server.packs.resources.ResourceManager>> CLIENT_RELOAD = new CopyOnWriteArrayList<>();
    public static final List<Object> ITEM_TOOLTIP = new CopyOnWriteArrayList<>();

    /** Set on the server thread while a permission is being asked, when listeners that act must not run. */
    public static boolean asking;

    /** The listeners of an event that act on the world; none while a permission is only being asked. */
    public static <T> List<T> acting(List<T> listeners) {
        return asking ? List.of() : listeners;
    }

    private Events() {}
}
