package com.itmecasey.barelycore.mixin;

import com.itmecasey.barelycore.internal.VanillaRestyle;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Hook for Restyle Vanilla, see {@link VanillaRestyle}. */
@Mixin(TextureManager.class)
public abstract class RestyledTextureMixin {
    @Inject(method = "getTexture", at = @At("HEAD"), remap = false, require = 0)
    private void barelycore$restyle(Identifier id, CallbackInfoReturnable<?> cir) {
        VanillaRestyle.beforeTexture(id.getNamespace(), id.getPath());
    }
}
