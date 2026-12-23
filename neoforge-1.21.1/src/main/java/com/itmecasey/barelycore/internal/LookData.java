package com.itmecasey.barelycore.internal;

import com.itmecasey.barelycore.api.look.BlockLook;
import net.neoforged.neoforge.client.model.data.ModelProperty;

/** The model data that carries a block's look to the chunk renderer. */
public final class LookData {
    public static final ModelProperty<BlockLook> LOOK = new ModelProperty<>();

    private LookData() {
    }
}
