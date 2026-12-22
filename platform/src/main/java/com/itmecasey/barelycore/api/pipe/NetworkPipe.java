package com.itmecasey.barelycore.api.pipe;

import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;

/**
 * A block entity that is part of networks that run through pipes. A mod that builds a network asks this instead of knowing
 * the pipe, so a pipe of one mod can carry the network of another.
 */
public interface NetworkPipe {
    /** Barely Storage's item network, which a Storage Pipe carries. */
    Identifier STORAGE = Identifier.fromNamespaceAndPath("barelystorage", "storage");

    /** Whether the pipe carries a network at all. */
    boolean carries(Identifier network);

    /** Whether it carries the network through this side to the block there. */
    boolean joins(Identifier network, Direction side);
}
