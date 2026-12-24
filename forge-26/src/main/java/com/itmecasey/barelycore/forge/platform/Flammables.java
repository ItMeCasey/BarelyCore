package com.itmecasey.barelycore.forge.platform;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FireBlock;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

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
        try {
            ObfuscationReflectionHelper.findMethod(FireBlock.class, "setFlammable", Block.class, int.class, int.class)
                    .invoke(Blocks.FIRE, block.get(), odds.ignite(), odds.burn());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot make " + block.get() + " flammable", e);
        }
    }
}
