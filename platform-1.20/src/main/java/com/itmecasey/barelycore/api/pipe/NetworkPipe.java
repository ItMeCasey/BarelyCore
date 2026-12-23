package com.itmecasey.barelycore.api.pipe;

import com.itmecasey.barelycore.internal.Ids;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;

/**
 * A block entity that is part of networks that run through pipes. A mod that builds a network asks this instead of knowing
 * the pipe, so a pipe of one mod can carry the network of another.
 */
public interface NetworkPipe {
    /** Barely Storage's item network, which a Storage Pipe carries. */
    ResourceLocation STORAGE = Ids.of("barelystorage", "storage");

    /** Whether the pipe carries a network at all. */
    boolean carries(ResourceLocation network);

    /** Whether it carries the network through this side to the block there. */
    boolean joins(ResourceLocation network, Direction side);
}
