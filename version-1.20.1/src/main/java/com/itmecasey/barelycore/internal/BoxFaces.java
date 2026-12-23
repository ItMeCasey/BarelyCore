package com.itmecasey.barelycore.internal;

import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockElementFace;
import net.minecraft.client.renderer.block.model.BlockFaceUV;
import net.minecraft.client.renderer.block.model.FaceBakery;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BlockModelRotation;
import net.minecraft.core.Direction;
import org.joml.Vector3f;

/** Bakes one face of a box, which takes other arguments on each version. */
public final class BoxFaces {
    private static final FaceBakery BAKERY = new FaceBakery();

    private BoxFaces() {
    }

    /** A face of the box from {@code from} to {@code to}, in block pixels, with the texture part {@code uv}: u1, v1, u2, v2. */
    public static BakedQuad bake(Vector3f from, Vector3f to, float[] uv, TextureAtlasSprite sprite, Direction side) {
        return BAKERY.bakeQuad(from, to, new BlockElementFace(null, -1, "", new BlockFaceUV(uv, 0)), sprite, side,
                BlockModelRotation.X0_Y0, null, true, sprite.contents().name());
    }
}
