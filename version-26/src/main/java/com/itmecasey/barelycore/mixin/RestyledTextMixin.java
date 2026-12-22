package com.itmecasey.barelycore.mixin;

import com.itmecasey.barelycore.internal.VanillaRestyle;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Hook for Restyle Vanilla, see {@link VanillaRestyle}. */
@Mixin(GuiGraphicsExtractor.class)
public abstract class RestyledTextMixin {
    @ModifyVariable(method = "text*", at = @At("HEAD"), argsOnly = true, ordinal = 2, remap = false, require = 0)
    private int barelycore$labelColor(int color) {
        return VanillaRestyle.textColor(color);
    }
}
