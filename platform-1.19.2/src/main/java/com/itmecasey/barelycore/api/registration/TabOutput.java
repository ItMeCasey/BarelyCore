package com.itmecasey.barelycore.api.registration;

import net.minecraft.world.level.ItemLike;

/** Receives the items of a creative tab. */
public interface TabOutput {
    void accept(ItemLike item);
}
