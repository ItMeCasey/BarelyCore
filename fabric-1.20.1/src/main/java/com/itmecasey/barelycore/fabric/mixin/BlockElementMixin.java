package com.itmecasey.barelycore.fabric.mixin;

import com.itmecasey.barelycore.fabric.GlowingElement;
import net.minecraft.client.renderer.block.model.BlockElement;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(BlockElement.class)
public abstract class BlockElementMixin implements GlowingElement {
    @Unique
    private int barelycore$light;

    @Override
    public int barelycore$glow() {
        return barelycore$light;
    }

    @Override
    public void barelycore$glow(int light) {
        barelycore$light = light;
    }
}
