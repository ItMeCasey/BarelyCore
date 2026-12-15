package com.itmecasey.barelycore.internal;

import com.mojang.brigadier.CommandDispatcher;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.level.ItemLike;

/** The listeners mods have added; each loader layer runs them from its own events. */
public final class Events {
    public record TabItems(net.minecraft.resources.ResourceLocation tab, List<Supplier<? extends ItemLike>> items) {}

    public static final List<Consumer<MinecraftServer>> SERVER_STARTED = new CopyOnWriteArrayList<>();
    public static final List<Consumer<MinecraftServer>> SERVER_STOPPING = new CopyOnWriteArrayList<>();
    public static final List<Consumer<MinecraftServer>> SERVER_TICK = new CopyOnWriteArrayList<>();
    public static final List<Consumer<ServerPlayer>> PLAYER_JOIN = new CopyOnWriteArrayList<>();
    public static final List<BiConsumer<CommandDispatcher<CommandSourceStack>, CommandBuildContext>> COMMANDS =
            new CopyOnWriteArrayList<>();
    public static final List<TabItems> TAB_ITEMS = new CopyOnWriteArrayList<>();
    /** Client listeners, typed loosely so a server never loads the client class. */
    public static final List<Consumer<Object>> CLIENT_TICK = new CopyOnWriteArrayList<>();

    private Events() {}
}
