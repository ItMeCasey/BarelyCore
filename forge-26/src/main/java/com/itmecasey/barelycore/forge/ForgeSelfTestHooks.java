package com.itmecasey.barelycore.forge;

import com.itmecasey.barelycore.selftest.SelfTestHooks;
import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

final class ForgeSelfTestHooks implements SelfTestHooks {
    private ServerPlayer player;

    /** Forge storage has no transactions, so there is nothing to cancel and the work is not run. */
    @Override
    public void cancelled(Runnable work) {}

    /** A player that is never added to the world. */
    @Override
    public ServerPlayer fakePlayer(ServerLevel level) {
        if (player == null) {
            player = new ServerPlayer(level.getServer(), level,
                    new GameProfile(UUID.nameUUIDFromBytes("barelycore-selftest".getBytes()), "BarelyCoreTest"),
                    ClientInformation.createDefault());
        }
        return player;
    }
}
