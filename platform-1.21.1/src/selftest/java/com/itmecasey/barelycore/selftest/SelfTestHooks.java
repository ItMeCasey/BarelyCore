package com.itmecasey.barelycore.selftest;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** The two things the shared checks cannot do without the loader. */
public interface SelfTestHooks {
    /** Runs the work inside a transaction that is then thrown away. */
    void cancelled(Runnable work);

    ServerPlayer fakePlayer(ServerLevel level);
}
