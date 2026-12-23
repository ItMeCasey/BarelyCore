package com.itmecasey.barelycore.internal;

import net.minecraft.world.entity.player.Player;

/** How far a player reaches, which each version keeps in another place. */
public final class Reach {
    private Reach() {
    }

    public static double blocks(Player player) {
        return player.blockInteractionRange();
    }
}
