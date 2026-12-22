package com.itmecasey.barelycore.internal.client.look;

import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;

/** The textures and models one block's looks may use, which have to be known before the game loads them. */
public record LookSpec(Identifier particle, Set<Identifier> textures, Set<Identifier> models) {
    private static final Map<Supplier<? extends Block>, LookSpec> ALL = new LinkedHashMap<>();
    private static final Set<Supplier<? extends Block>> PIPES = new HashSet<>();
    private static final Set<Identifier> PART_TEXTURES = new HashSet<>();
    private static final Set<Identifier> PART_MODELS = new HashSet<>();

    public static synchronized void add(Supplier<? extends Block> block, Identifier particle, Collection<Identifier> textures,
            Collection<Identifier> models) {
        ALL.put(block, new LookSpec(particle, Set.copyOf(textures), Set.copyOf(models)));
    }

    /** Marks a block as a pipe that takes side parts, so it can draw the parts of every mod. */
    public static synchronized void takesParts(Supplier<? extends Block> block) {
        PIPES.add(block);
    }

    public static synchronized void addPart(Collection<Identifier> textures, Collection<Identifier> models) {
        PART_TEXTURES.addAll(textures);
        PART_MODELS.addAll(models);
    }

    /** Every block with a look, by block. Call it once blocks are registered. */
    public static synchronized Map<Block, LookSpec> all() {
        Map<Block, LookSpec> blocks = new LinkedHashMap<>();
        ALL.forEach((block, spec) -> blocks.put(block.get(), PIPES.contains(block)
                ? new LookSpec(spec.particle(), join(spec.textures(), PART_TEXTURES), join(spec.models(), PART_MODELS)) : spec));
        return blocks;
    }

    private static Set<Identifier> join(Set<Identifier> a, Set<Identifier> b) {
        Set<Identifier> all = new HashSet<>(a);
        all.addAll(b);
        return Set.copyOf(all);
    }
}
