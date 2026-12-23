package com.itmecasey.barelycore.api.pipe;

import net.minecraft.core.Direction;

/** A pipe's block entity that takes parts on its sides. Implement it on a {@code BlockEntity}. */
public interface SidePartHost extends NetworkPipe {
    SideParts parts();

    /** A part was added, removed or looks different: save, send, and work the connections out again. */
    void partsChanged();

    /** Whether a new part of this kind can go on a side now: by default when the side is free and the pipe carries its network. */
    default boolean takesPart(SidePartType type, Direction side) {
        return !parts().occupied(side) && carries(type.network());
    }
}
