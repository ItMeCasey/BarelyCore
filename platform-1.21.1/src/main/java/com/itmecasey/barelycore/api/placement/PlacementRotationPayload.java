package com.itmecasey.barelycore.api.placement;

import com.itmecasey.barelycore.api.network.BarelyCorePayloads;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

/**
 * Client-to-server payload syncing a player's placement rotation offset ({@code 0..3} quarter-turns clockwise)
 * so multiplayer and dedicated servers place the exact same facing shown by the client ghost preview.
 */
public record PlacementRotationPayload(int turns) implements CustomPacketPayload {
    public static final Type<PlacementRotationPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath("barelycore", "placement_rotation"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PlacementRotationPayload> CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, PlacementRotationPayload::turns,
                    PlacementRotationPayload::new
            );

    private static final AtomicBoolean REGISTERED = new AtomicBoolean();

    public PlacementRotationPayload {
        turns = PlacementRotationState.normalize(turns);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /** Registers this payload once during mod initialization. Safe to call repeatedly. */
    public static void register() {
        if (REGISTERED.compareAndSet(false, true)) {
            BarelyCorePayloads.playToServer(TYPE, CODEC, (payload, player) ->
                    PlacementRotationState.setServerRotation(player.getUUID(), payload.turns()));
            com.itmecasey.barelycore.api.event.BarelyCoreEvents.playerLeave(player ->
                    PlacementRotationState.clearServerRotation(player.getUUID()));
        }
    }

    /** Applies the server-synced rotation offset for {@code player} to a horizontal base facing. */
    public static Direction applyFor(Player player, Direction base) {
        if (base == null || !base.getAxis().isHorizontal()) {
            return base;
        }
        int turns = player == null ? 0 : PlacementRotationState.getServerRotation(player.getUUID());
        return Direction.from2DDataValue(PlacementRotationState.rotateHorizontalIndex(base.get2DDataValue(), turns));
    }
}
