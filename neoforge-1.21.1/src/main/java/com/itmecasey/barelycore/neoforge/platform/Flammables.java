package com.itmecasey.barelycore.neoforge.platform;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FireBlock;

/** The blocks mods made flammable, given to Minecraft's fire once every block is registered. */
public final class Flammables {
    private static final Map<Supplier<? extends Block>, Odds> BLOCKS = new ConcurrentHashMap<>();
    private static boolean registered;

    private record Odds(int ignite, int burn) {
    }

    private Flammables() {
    }

    static synchronized void add(Supplier<? extends Block> block, int ignite, int burn) {
        Odds odds = new Odds(ignite, burn);
        if (registered) {
            set(block, odds);
        } else {
            BLOCKS.put(block, odds);
        }
    }

    public static synchronized void apply() {
        registered = true;
        BLOCKS.forEach(Flammables::set);
        BLOCKS.clear();
    }

    private static void set(Supplier<? extends Block> block, Odds odds) {
        ((FireBlock) Blocks.FIRE).setFlammable(block.get(), odds.ignite(), odds.burn());
    }
}
