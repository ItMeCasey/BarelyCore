package com.itmecasey.barelycore.neoforge;

import com.itmecasey.barelycore.selftest.SelfTestHooks;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

final class NeoForgeSelfTestHooks implements SelfTestHooks {
    /** This version has no transfer transactions, so there is nothing to cancel and the work is not run. */
    @Override
    public void cancelled(Runnable work) {
    }

    @Override
    public ServerPlayer fakePlayer(ServerLevel level) {
        return FakePlayerFactory.getMinecraft(level);
    }
}
