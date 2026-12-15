package com.itmecasey.barelycore.fabric.platform;

import com.itmecasey.barelycore.api.network.BarelyCorePayload;
import com.itmecasey.barelycore.api.network.PayloadCodec;
import com.itmecasey.barelycore.api.network.PayloadType;
import java.util.function.BiConsumer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.world.entity.player.Player;

/** Client-only networking calls, kept apart so a server never loads them. */
final class FabricClientNetworking {
    private FabricClientNetworking() {}

    static <T extends BarelyCorePayload> void receive(PayloadType<T> type, PayloadCodec<T> codec, BiConsumer<T, Player> handler) {
        ClientPlayNetworking.registerGlobalReceiver(type.id(), (client, listener, buffer, sender) -> {
            T payload = codec.decode(buffer);
            client.execute(() -> handler.accept(payload, client.player));
        });
    }

    static <T extends BarelyCorePayload> void send(PayloadType<T> type, PayloadCodec<T> codec, T payload) {
        var buffer = PacketByteBufs.create();
        codec.encode(buffer, payload);
        ClientPlayNetworking.send(type.id(), buffer);
    }
}
