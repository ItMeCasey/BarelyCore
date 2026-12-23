package com.itmecasey.barelycore.fabric.mixin;

import com.itmecasey.barelycore.fabric.GlowingElement;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockElement;
import net.minecraft.client.renderer.block.model.BlockElementFace;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Writes the light of an element into the corners of its faces, where renderers take the brighter of it and the world's light. */
@Mixin(BlockModel.class)
public abstract class BlockModelMixin {
    /** Where the light is in the eight numbers of a corner. */
    @Unique
    private static final int LIGHT = 6;

    @Inject(method = "bakeFace", at = @At("RETURN"))
    private static void barelycore$light(BlockElement element, BlockElementFace face, TextureAtlasSprite sprite, Direction side,
            ModelState state, ResourceLocation id, CallbackInfoReturnable<BakedQuad> cir) {
        int light = ((GlowingElement) (Object) element).barelycore$glow();
        if (light > 0) {
            int[] corners = cir.getReturnValue().getVertices();
            for (int i = LIGHT; i < corners.length; i += corners.length / 4) {
                corners[i] = light << 4 | light << 20;
            }
        }
    }
}
