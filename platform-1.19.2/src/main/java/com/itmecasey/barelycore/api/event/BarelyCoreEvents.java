package com.itmecasey.barelycore.api.event;

import com.itmecasey.barelycore.internal.Events;
import com.mojang.brigadier.CommandDispatcher;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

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

    public static void playerJoin(Consumer<ServerPlayer> listener) {
        Events.PLAYER_JOIN.add(Objects.requireNonNull(listener, "listener"));
    }

    /** Adds commands each time the server builds its command tree, including after a reload. */
    public static void commands(BiConsumer<CommandDispatcher<CommandSourceStack>, CommandBuildContext> listener) {
        Events.COMMANDS.add(Objects.requireNonNull(listener, "listener"));
    }
}
