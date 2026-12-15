package com.itmecasey.barelycore.api.network;

import com.itmecasey.barelycore.internal.platform.Platform;
import java.util.Objects;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * Registers and sends custom payloads. Register while the mod is being constructed; payload records, codecs and
 * handlers stay with the mod. Handlers run on the main thread, so they may change game state directly.
 */
public final class BarelyCorePayloads {
    private BarelyCorePayloads() {}

    /**
     * The protocol version of the payloads in a namespace, {@code 1} unless set; call before registering them. A client
     * and server with different versions refuse to connect. NeoForge checks this; Fabric has no payload versions.
     */
    public static void protocolVersion(String namespace, String version) {
        Platform.get().protocolVersion(Objects.requireNonNull(namespace, "namespace"), Objects.requireNonNull(version, "version"));
    }

    /** A client-to-server payload; the handler gets the sending player. */
    public static <T extends CustomPacketPayload> void playToServer(CustomPacketPayload.Type<T> type,
            StreamCodec<? super RegistryFriendlyByteBuf, T> codec, BiConsumer<T, ServerPlayer> handler) {
        Platform.get().playToServer(Objects.requireNonNull(type, "type"), Objects.requireNonNull(codec, "codec"),
                Objects.requireNonNull(handler, "handler"));
    }

    /** A server-to-client payload the client must support; the handler gets the client's player. */
    public static <T extends CustomPacketPayload> void playToClient(CustomPacketPayload.Type<T> type,
            StreamCodec<? super RegistryFriendlyByteBuf, T> codec, BiConsumer<T, Player> handler) {
        client(type, codec, handler, false);
    }

    /** A server-to-client payload that clients without it may ignore. */
    public static <T extends CustomPacketPayload> void optionalPlayToClient(CustomPacketPayload.Type<T> type,
            StreamCodec<? super RegistryFriendlyByteBuf, T> codec, BiConsumer<T, Player> handler) {
        client(type, codec, handler, true);
    }

    private static <T extends CustomPacketPayload> void client(CustomPacketPayload.Type<T> type,
            StreamCodec<? super RegistryFriendlyByteBuf, T> codec, BiConsumer<T, Player> handler, boolean optional) {
        Platform.get().playToClient(Objects.requireNonNull(type, "type"), Objects.requireNonNull(codec, "codec"),
                Objects.requireNonNull(handler, "handler"), optional);
    }

    /** Sends a payload to every player who has the chunk at {@code pos} loaded, for block and machine updates. */
    public static void sendToTracking(ServerLevel level, BlockPos pos, CustomPacketPayload payload) {
        Platform.get().sendToTracking(Objects.requireNonNull(level, "level"), Objects.requireNonNull(pos, "pos"),
                Objects.requireNonNull(payload, "payload"));
    }

    /** Sends a payload to every player on the server. */
    public static void sendToAll(MinecraftServer server, CustomPacketPayload payload) {
        Objects.requireNonNull(payload, "payload");
        for (ServerPlayer player : Objects.requireNonNull(server, "server").getPlayerList().getPlayers()) {
            sendToPlayer(player, payload);
        }
    }

    /** Sends a payload from client-only code to the connected server. */
    public static void sendToServer(CustomPacketPayload payload) {
        Platform.get().sendToServer(Objects.requireNonNull(payload, "payload"));
    }

    /** Sends a payload from the server to one player. */
    public static void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
        Platform.get().sendToPlayer(Objects.requireNonNull(player, "player"), Objects.requireNonNull(payload, "payload"));
    }
}
