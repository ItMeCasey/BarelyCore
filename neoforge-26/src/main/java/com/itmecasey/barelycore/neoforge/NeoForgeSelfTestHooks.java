package com.itmecasey.barelycore.neoforge;

import com.itmecasey.barelycore.selftest.SelfTestHooks;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.transfer.transaction.Transaction;

final class NeoForgeSelfTestHooks implements SelfTestHooks {
    @Override
    public void cancelled(Runnable work) {
        try (Transaction cancelled = Transaction.openRoot()) {
            work.run();
        }
    }

    @Override
    public ServerPlayer fakePlayer(ServerLevel level) {
        return FakePlayerFactory.getMinecraft(level);
    }
}
