package com.itmecasey.barelycore.fabric.platform;

import com.itmecasey.barelycore.selftest.SelfTestHooks;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public final class FabricSelfTestHooks implements SelfTestHooks {
    @Override
    public void cancelled(Runnable work) {
        try (Transaction cancelled = Transaction.openOuter()) {
            work.run();
        }
    }

    @Override
    public ServerPlayer fakePlayer(ServerLevel level) {
        return FakePlayer.get(level);
    }
}
