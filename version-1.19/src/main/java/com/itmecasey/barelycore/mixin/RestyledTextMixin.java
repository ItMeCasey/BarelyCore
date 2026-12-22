package com.itmecasey.barelycore.mixin;

import com.itmecasey.barelycore.internal.VanillaRestyle;
import net.minecraft.client.gui.Font;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Hook for Restyle Vanilla, see {@link VanillaRestyle}. Methods are named for every mapping a game can run with. */
@Mixin(Font.class)
public abstract class RestyledTextMixin {
    @ModifyVariable(method = {"drawInternal*", "m_92726_", "m_92803_", "m_92866_", "m_92908_", "m_252873_", "m_252966_",
            "m_271880_", "m_272085_", "method_22941", "method_27520", "method_1723", "method_27529"},
            at = @At("HEAD"), argsOnly = true, ordinal = 0, remap = false, require = 0)
    private int barelycore$labelColor(int color) {
        return VanillaRestyle.textColor(color);
    }
}
