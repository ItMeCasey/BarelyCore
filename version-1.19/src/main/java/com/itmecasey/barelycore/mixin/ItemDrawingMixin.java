package com.itmecasey.barelycore.mixin;

import com.itmecasey.barelycore.api.client.ItemDrawing;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Hook for {@link ItemDrawing}. Methods are named for every mapping a game can run with. */
@Mixin(ItemRenderer.class)
public abstract class ItemDrawingMixin {
    @ModifyVariable(method = {"getModel", "m_174264_", "method_4019", "render", "m_115143_", "method_23179"},
            at = @At("HEAD"), argsOnly = true, remap = false, require = 0)
    private ItemStack barelycore$drawn(ItemStack stack) {
        return ItemDrawing.drawn(stack);
    }
}
