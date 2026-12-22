package com.itmecasey.barelycore.forge;

import com.itmecasey.barelycore.selftest.SelfTestHooks;
import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;

final class ForgeSelfTestHooks implements SelfTestHooks {
    private ServerPlayer player;

    /** Forge storage has no transactions, so there is nothing to cancel and the work is not run. */
    @Override
    public void cancelled(Runnable work) {}

    /** A survival player that is never added to the world. */
    @Override
    public ServerPlayer fakePlayer(ServerLevel level) {
        if (player == null) {
            player = new ServerPlayer(level.getServer(), level,
                    new GameProfile(UUID.nameUUIDFromBytes("barelycore-selftest".getBytes()), "BarelyCoreTest"),
                    ClientInformation.createDefault());
            // Sets the player's connection, which Forge sends to when a break is canceled.
            new SilentConnection(level, player);
            // GameTestServer defaults new players to creative; clear instabuild so held-item swaps behave as survival.
            player.getAbilities().instabuild = false;
        }
        return player;
    }

    private static final class SilentConnection extends ServerGamePacketListenerImpl {
        SilentConnection(ServerLevel level, ServerPlayer player) {
            super(level.getServer(), new Connection(PacketFlow.SERVERBOUND), player,
                    CommonListenerCookie.createInitial(player.getGameProfile(), false));
        }

        @Override
        public void send(Packet<?> packet) {}
    }
}
