package com.itmecasey.barelycore.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Accesses vanilla container screen panel bounds for BarelyCore's title-bar dragging and header buttons. */
@Mixin(AbstractContainerScreen.class)
public interface ContainerChromeAccessor {
    @Accessor("leftPos")
    int barelycore$leftPos();

    @Accessor("leftPos")
    void barelycore$setLeftPos(int leftPos);

    @Accessor("topPos")
    int barelycore$topPos();

    @Accessor("topPos")
    void barelycore$setTopPos(int topPos);

    @Accessor("imageWidth")
    int barelycore$imageWidth();

    @Accessor("imageHeight")
    int barelycore$imageHeight();
}
