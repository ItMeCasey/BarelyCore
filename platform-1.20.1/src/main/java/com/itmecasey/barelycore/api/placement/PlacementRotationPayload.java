package com.itmecasey.barelycore.api.placement;

import com.itmecasey.barelycore.api.network.BarelyCorePayload;
import com.itmecasey.barelycore.api.network.BarelyCorePayloads;
import com.itmecasey.barelycore.api.network.PayloadCodec;
import com.itmecasey.barelycore.api.network.PayloadType;
import com.itmecasey.barelycore.internal.Ids;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;

/**
 * Client-to-server payload syncing a player's placement rotation offset ({@code 0..3} quarter-turns clockwise)
 * for MC 1.20.1 using Barely Core's {@link PayloadCodec} and {@link BarelyCorePayload}.
 */
public record PlacementRotationPayload(int turns) implements BarelyCorePayload {
    public static final PayloadType<PlacementRotationPayload> TYPE =
            new PayloadType<>(Ids.of("barelycore", "placement_rotation"));

    public static final PayloadCodec<PlacementRotationPayload> CODEC = PayloadCodec.of(
            (buf, value) -> buf.writeVarInt(value.turns()),
            buf -> new PlacementRotationPayload(buf.readVarInt())
    );

    private static final AtomicBoolean REGISTERED = new AtomicBoolean();

    public PlacementRotationPayload {
        turns = PlacementRotationState.normalize(turns);
    }

    @Override
    public PayloadType<? extends BarelyCorePayload> type() {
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
