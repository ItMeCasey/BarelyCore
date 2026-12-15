package com.itmecasey.barelycore.fabric.platform;

import com.itmecasey.barelycore.selftest.SelfTestHooks;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public final class FabricSelfTestHooks implements SelfTestHooks {
    private ServerPlayer player;
    @Override
    public void cancelled(Runnable work) {
        try (Transaction cancelled = Transaction.openOuter()) {
            work.run();
        }
    }

    @Override
    public ServerPlayer fakePlayer(ServerLevel level) {
        if (player == null) {
            player = new ServerPlayer(level.getServer(), level, new com.mojang.authlib.GameProfile(
                    java.util.UUID.nameUUIDFromBytes("barelycore-selftest".getBytes()), "BarelyCoreTest"), null);
        }
        return player;
    }
}
