package com.itmecasey.barelycore.internal.client.look;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.itmecasey.barelycore.api.look.BlockLook;
import com.itmecasey.barelycore.api.pipe.PipeBox;
import com.itmecasey.barelycore.internal.client.look.LookModel.Layer;
import com.mojang.blaze3d.platform.NativeImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockElementFace;
import net.minecraft.client.renderer.block.model.BlockFaceUV;
import net.minecraft.client.renderer.block.model.FaceBakery;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.client.resources.model.BlockModelRotation;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceMetadata;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

@SuppressWarnings("deprecation") // only Forge marks SpriteContents' constructor, and this test is shared
class LookModelTest {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("test", "block/texture");
    private static final ResourceLocation MODEL = ResourceLocation.fromNamespaceAndPath("test", "block/model");
    private static final TextureAtlasSprite SPRITE = new Sprite();

    private static final class Sprite extends TextureAtlasSprite {
        Sprite() {
            super(ResourceLocation.withDefaultNamespace("atlas"), new SpriteContents(TEXTURE, new FrameSize(16, 16),
                    new NativeImage(16, 16, true), ResourceMetadata.EMPTY), 64, 64, 16, 32);
        }
    }

    private static final class Model extends LookModel {
        Model(Baked baked) {
            super(baked);
        }
    }

    /** Solid on the left half, holes in the upper right quarter, glass in the lower right one. */
    private static SpriteAlpha alpha() {
        byte[] alpha = new byte[256];
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                alpha[y * 16 + x] = (byte) (x < 8 ? 255 : y < 8 ? 0 : 100);
            }
        }
        return new SpriteAlpha(texture -> new SpriteAlpha.Picture(16, 16, alpha));
    }

    private static List<LookModel.Quad> cube(float x, float y, float z, BlockModelRotation turn) {
        List<LookModel.Quad> quads = new ArrayList<>();
        for (Direction side : Direction.values()) {
            BakedQuad quad = new FaceBakery().bakeQuad(new Vector3f(1 + x, 2 + y, 3 + z), new Vector3f(5 + x, 7 + y, 9 + z),
                    new BlockElementFace(null, -1, "", new BlockFaceUV(new float[] {0, 0, 4, 4}, 0)), SPRITE, side, turn, null, true);
            quads.add(new LookModel.Quad(quad, side, Layer.SOLID, true));
        }
        return quads;
    }

    private static Model model() {
        Map<BlockLook.Model, List<LookModel.Quad>> models = new HashMap<>();
        for (int x = 0; x < 4; x++) {
            for (int y = 0; y < 4; y++) {
                models.put(new BlockLook.Model(MODEL, x, y), cube(0, 0, 0, BlockModelRotation.by(x * 90, y * 90)));
            }
        }
        return new Model(new LookModel.Baked(Map.of(TEXTURE, SPRITE), models, SPRITE, alpha()));
    }

    private static float[] positions(BakedQuad quad) {
        float[] positions = new float[12];
        for (int i = 0; i < 12; i++) {
            positions[i] = Float.intBitsToFloat(quad.getVertices()[i / 3 * 8 + i % 3]);
        }
        return positions;
    }

    @Test
    void movedModelIsTheModelMovedBeforeItIsTurned() {
        Model model = model();
        for (int x = 0; x < 4; x++) {
            for (int y = 0; y < 4; y++) {
                var ready = model.ready(new BlockLook(List.of(new BlockLook.Model(MODEL, x, y).moved(2, 3, 4))));
                var expected = cube(2, 3, 4, BlockModelRotation.by(x * 90, y * 90));
                assertEquals(6, ready.all().size());
                for (int i = 0; i < 6; i++) {
                    assertArrayEquals(positions(expected.get(i).quad()), positions(ready.all().get(i).quad()), 1e-4F, x + " " + y + " " + i);
                    assertEquals(expected.get(i).quad().getDirection(), ready.all().get(i).quad().getDirection());
                }
                assertEquals(6, ready.quads(Layer.SOLID, null).size());
            }
        }
    }

    @Test
    void modelInPlaceKeepsItsSides() {
        var ready = model().ready(new BlockLook(List.of(new BlockLook.Model(MODEL, 0, 0))));
        assertEquals(1, ready.quads(Layer.SOLID, Direction.UP).size());
        assertEquals(1, ready.quads(null, Direction.UP).size());
        assertEquals(0, ready.quads(Layer.CUTOUT, Direction.UP).size());
        assertEquals(0, ready.quads(null, null).size());
    }

    @Test
    void boxFacesTakeTheirPlaceTextureAndLayer() {
        PipeBox box = new PipeBox(4, 0, 4, 12, 2, 12);
        assertEquals(Layer.SOLID, only(box, new BlockLook.Face(Direction.UP, TEXTURE, 0, 0, 8, 16)).layer());
        assertEquals(Layer.CUTOUT, only(box, new BlockLook.Face(Direction.UP, TEXTURE, 0, 0, 16, 8)).layer());
        assertEquals(Layer.TRANSLUCENT, only(box, new BlockLook.Face(Direction.UP, TEXTURE)).layer());
        // Mirrored textures are the same part.
        assertEquals(Layer.SOLID, only(box, new BlockLook.Face(Direction.UP, TEXTURE, 8, 16, 0, 0)).layer());
        BakedQuad top = only(box, new BlockLook.Face(Direction.UP, TEXTURE, 0, 0, 8, 16)).quad();
        assertEquals(Direction.UP, top.getDirection());
        float[] positions = positions(top);
        for (int i = 0; i < 12; i += 3) {
            assertEquals(0.125F, positions[i + 1], 1e-6F);
            assertEquals(0.25F, Math.abs(positions[i] - 0.5F), 1e-6F);
        }
    }

    private static LookModel.Quad only(PipeBox box, BlockLook.Face face) {
        var all = model().ready(new BlockLook(List.of(new BlockLook.Cuboid(box, List.of(face))))).all();
        assertEquals(1, all.size());
        return all.get(0);
    }

    @Test
    void equalLooksShareQuadsAndUnnamedPiecesAreRefused() {
        Model model = model();
        assertSame(model.ready(new BlockLook(List.of(new BlockLook.Model(MODEL, 1, 2)))),
                model.ready(new BlockLook(List.of(new BlockLook.Model(MODEL, 1, 2)))));
        assertEquals(0, model.ready(null).all().size());
        var other = ResourceLocation.fromNamespaceAndPath("test", "block/other");
        assertThrows(IllegalArgumentException.class, () -> model.ready(new BlockLook(List.of(new BlockLook.Model(other, 0, 0)))));
        assertThrows(IllegalArgumentException.class, () -> model.ready(new BlockLook(List.of(
                new BlockLook.Cuboid(new PipeBox(0, 0, 0, 1, 1, 1), List.of(new BlockLook.Face(Direction.UP, other)))))));
    }
}
