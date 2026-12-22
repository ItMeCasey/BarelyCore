package com.itmecasey.barelycore.mixin;

import com.itmecasey.barelycore.internal.VanillaRestyle;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Hook for Restyle Vanilla, see {@link VanillaRestyle}. Methods are named for every mapping a game can run with. */
@Mixin(TextureManager.class)
public abstract class RestyledTextureMixin {
    @Inject(method = {"getTexture", "m_118506_", "method_4619"}, at = @At("HEAD"), remap = false, require = 0)
    private void barelycore$restyle(ResourceLocation id, CallbackInfoReturnable<?> cir) {
        VanillaRestyle.beforeTexture(id.getNamespace(), id.getPath());
    }
}
