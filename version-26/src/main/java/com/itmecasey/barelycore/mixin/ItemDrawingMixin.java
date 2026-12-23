package com.itmecasey.barelycore.mixin;

import com.itmecasey.barelycore.api.client.ItemDrawing;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Hook for {@link ItemDrawing}. */
@Mixin(ItemModelResolver.class)
public abstract class ItemDrawingMixin {
    @ModifyVariable(method = "appendItemLayers", at = @At("HEAD"), argsOnly = true, remap = false)
    private ItemStack barelycore$drawn(ItemStack stack) {
        return ItemDrawing.drawn(stack);
    }
}
