package com.itmecasey.barelycore.internal.client.look;

import com.itmecasey.barelycore.api.look.BlockLook;
import com.itmecasey.barelycore.api.pipe.PipeBox;
import com.itmecasey.barelycore.internal.compat.ClientCompat;
import com.mojang.math.Quadrant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.renderer.block.dispatch.BlockModelRotation;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.block.dispatch.Variant;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ResolvableModel;
import net.minecraft.client.resources.model.SimpleModelWrapper;
import net.minecraft.client.resources.model.cuboid.CuboidFace;
import net.minecraft.client.resources.model.cuboid.FaceBakery;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/** The model of a block that draws whatever {@link BlockLook} its block entity gives. Each loader adds how it reads that. */
@SuppressWarnings("deprecation") // Forge's replacement does not exist on Fabric, and this class is shared
public abstract class LookModel implements BlockStateModel {
    /** Boxes are baked long after loading, on the chunk threads, where the model baker's own sharing is not allowed. */
    private static final ModelBaker.Interner NO_SHARING = new ModelBaker.Interner() {
        @Override
        public Vector3fc vector(Vector3fc vector) {
            return vector;
        }

        @Override
        public BakedQuad.MaterialInfo materialInfo(BakedQuad.MaterialInfo material) {
            return material;
        }
    };
    /** Looks kept baked; far more than differ in a world, and a stop for a mod whose looks never repeat. */
    private static final int CACHE_LIMIT = 4096;

    private final Baked baked;
    private final Map<BlockLook, List<BlockStateModelPart>> cache = new ConcurrentHashMap<>();

    /** Everything a look can use, baked once per resource load. */
    public record Baked(Map<Identifier, BakedQuad.MaterialInfo> textures, Map<BlockLook.Model, BlockStateModelPart> models,
                        Material.Baked particle, int flags) {
    }

    protected LookModel(Baked baked) {
        this.baked = baked;
    }

    public static void resolve(LookSpec spec, ResolvableModel.Resolver resolver) {
        spec.models().forEach(resolver::markDependency);
    }

    public static Baked bake(LookSpec spec, ModelBaker baker) {
        Map<Identifier, BakedQuad.MaterialInfo> textures = new HashMap<>();
        Map<BlockLook.Model, BlockStateModelPart> models = new HashMap<>();
        Quadrant[] turns = {Quadrant.R0, Quadrant.R90, Quadrant.R180, Quadrant.R270};
        int flags = 0;
        for (Identifier texture : spec.textures()) {
            var material = ClientCompat.material(baker.materials().get(new Material(texture), texture::toString));
            textures.put(texture, material);
            flags |= material.flags();
        }
        for (Identifier model : spec.models()) {
            for (int x = 0; x < 4; x++) {
                for (int y = 0; y < 4; y++) {
                    var part = new Variant(model).withXRot(turns[x]).withYRot(turns[y]).bake(baker);
                    models.put(new BlockLook.Model(model, x, y), part);
                    flags |= part.materialFlags();
                }
            }
        }
        return new Baked(textures, models, baker.materials().get(new Material(spec.particle()), spec.particle()::toString), flags);
    }

    /** The parts to draw for a look; nothing for {@code null}, which means the block entity has not arrived yet. */
    protected final List<BlockStateModelPart> parts(Object look) {
        if (!(look instanceof BlockLook known)) {
            return List.of();
        }
        var parts = cache.get(known);
        if (parts == null) {
            if (cache.size() >= CACHE_LIMIT) {
                cache.clear();
            }
            parts = build(known);
            cache.put(known, parts);
        }
        return parts;
    }

    private List<BlockStateModelPart> build(BlockLook look) {
        List<BlockStateModelPart> parts = new ArrayList<>();
        QuadCollection.Builder boxes = new QuadCollection.Builder();
        boolean any = false;
        for (BlockLook.Piece piece : look.pieces()) {
            switch (piece) {
                case BlockLook.Model model -> {
                    var part = baked.models().get(new BlockLook.Model(model.model(), model.x(), model.y()));
                    if (part == null) {
                        throw new IllegalArgumentException("Model " + model.model() + " was not given to BarelyCoreClient.blockLook");
                    }
                    parts.add(model.dx() == 0 && model.dy() == 0 && model.dz() == 0 ? part : moved(part, model));
                }
                case BlockLook.Cuboid cuboid -> {
                    if (!cuboid.box().hasVolume()) {
                        continue;
                    }
                    for (BlockLook.Face face : cuboid.faces()) {
                        boxes.addUnculledFace(quad(cuboid.box(), face));
                        any = true;
                    }
                }
            }
        }
        if (any) {
            parts.add(new SimpleModelWrapper(boxes.build(), true, baked.particle()));
        }
        return List.copyOf(parts);
    }

    private static BlockStateModelPart moved(BlockStateModelPart part, BlockLook.Model model) {
        Vector3f by = new Vector3f(model.dx() / 16, model.dy() / 16, model.dz() / 16);
        for (int i = 0; i < model.x(); i++) {
            by.set(by.x, by.z, -by.y);
        }
        for (int i = 0; i < model.y(); i++) {
            by.set(-by.z, by.y, by.x);
        }
        QuadCollection.Builder quads = new QuadCollection.Builder();
        // Moved away from the block's edge, or past it, so no neighbor hides a face.
        part.getQuads(null).forEach(quad -> quads.addUnculledFace(moved(quad, by)));
        for (Direction side : Direction.values()) {
            part.getQuads(side).forEach(quad -> quads.addUnculledFace(moved(quad, by)));
        }
        return new SimpleModelWrapper(quads.build(), part.useAmbientOcclusion(), part.particleMaterial());
    }

    private static BakedQuad moved(BakedQuad quad, Vector3fc by) {
        return new BakedQuad(new Vector3f(quad.position0()).add(by), new Vector3f(quad.position1()).add(by), new Vector3f(quad.position2()).add(by),
                new Vector3f(quad.position3()).add(by), quad.packedUV0(), quad.packedUV1(), quad.packedUV2(), quad.packedUV3(), quad.direction(), quad.materialInfo());
    }

    private BakedQuad quad(PipeBox box, BlockLook.Face face) {
        var material = baked.textures().get(face.texture());
        if (material == null) {
            throw new IllegalArgumentException("Texture " + face.texture() + " was not given to BarelyCoreClient.blockLook");
        }
        return FaceBakery.bakeQuad(NO_SHARING,
                new Vector3f((float) box.minX(), (float) box.minY(), (float) box.minZ()),
                new Vector3f((float) box.maxX(), (float) box.maxY(), (float) box.maxZ()),
                new CuboidFace.UVs(face.u1(), face.v1(), face.u2(), face.v2()), Quadrant.R0, material, face.direction(),
                BlockModelRotation.IDENTITY, null);
    }

    /** Without a place in the world there is no block entity to ask, so there is nothing to draw. */
    @Override
    public void collectParts(RandomSource random, List<BlockStateModelPart> output) {
    }

    @Override
    public Material.Baked particleMaterial() {
        return baked.particle();
    }

    @Override
    public int materialFlags() {
        return baked.flags();
    }
}
