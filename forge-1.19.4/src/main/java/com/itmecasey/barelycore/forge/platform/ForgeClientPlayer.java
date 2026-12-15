package com.itmecasey.barelycore.forge.platform;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

/** The local player, kept in its own class so a dedicated server never loads the client class. */
final class ForgeClientPlayer {
    private ForgeClientPlayer() {}

    static Player get() {
        return Minecraft.getInstance().player;
    }
}
