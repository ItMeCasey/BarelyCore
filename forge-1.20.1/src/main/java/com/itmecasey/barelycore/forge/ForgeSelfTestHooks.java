package com.itmecasey.barelycore.forge;

import com.itmecasey.barelycore.selftest.SelfTestHooks;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.util.FakePlayerFactory;

final class ForgeSelfTestHooks implements SelfTestHooks {
    /** Forge storage has no transactions, so there is nothing to cancel and the work is not run. */
    @Override
    public void cancelled(Runnable work) {}

    /** A player that is never added to the world. Forge's own has a connection, which a canceled break sends to. */
    @Override
    public ServerPlayer fakePlayer(ServerLevel level) {
        ServerPlayer player = FakePlayerFactory.getMinecraft(level);
        return player;
    }
}
