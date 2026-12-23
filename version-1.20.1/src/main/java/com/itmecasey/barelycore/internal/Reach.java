package com.itmecasey.barelycore.internal;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.player.Player;

/** How far a player reaches, which each version keeps in another place. */
public final class Reach {
    private Reach() {
    }

    /** Forge has an attribute for it that items change; Fabric has the game's fixed distance. */
    public static double blocks(Player player) {
        Attribute reach = BuiltInRegistries.ATTRIBUTE.get(Ids.of("forge", "block_reach"));
        double blocks = reach == null || player.getAttribute(reach) == null ? 4.5 : player.getAttributeValue(reach);
        return player.isCreative() ? blocks + 0.5 : blocks;
    }
}
