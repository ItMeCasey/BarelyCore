package com.itmecasey.barelycore.internal.client.look;

import com.itmecasey.barelycore.api.look.BlockLook;
import com.itmecasey.barelycore.api.pipe.PipeBox;
import com.itmecasey.barelycore.internal.BoxFaces;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.BlockModelRotation;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3f;

/** The model of a block that draws whatever {@link BlockLook} its block entity gives. Each loader adds how it reads that. */
@SuppressWarnings("deprecation") // Forge's replacement does not exist on Fabric, and this class is shared
public abstract class LookModel implements BakedModel {
    /** Looks kept baked; far more than differ in a world, and a stop for a mod whose looks never repeat. */
    private static final int CACHE_LIMIT = 4096;
    private static final int VERTICES = 4;

    private final Baked baked;
    private final Map<BlockLook, Ready> cache = new ConcurrentHashMap<>();

    /** How a quad is drawn. Newer versions work it out from the texture, so this does too, with nothing to set for a block. */
    public enum Layer { SOLID, CUTOUT, TRANSLUCENT }

    /**
     * One quad of a look.
     *
     * @param cull      the side whose neighbor hides it, or {@code null}
     * @param occlusion whether its model takes smooth lighting
     */
    public record Quad(BakedQuad quad, Direction cull, Layer layer, boolean occlusion) {
    }

    /** Everything a look can use, baked once per resource load. */
    public record Baked(Map<ResourceLocation, TextureAtlasSprite> textures, Map<BlockLook.Model, List<Quad>> models,
                        TextureAtlasSprite particle, SpriteAlpha alpha) {
    }

    /** A look's quads, also sorted the way chunks ask for them. */
    public static final class Ready {
        static final Ready NOTHING = new Ready(List.of());

        private record Key(Layer layer, Direction side) {
        }

        private final List<Quad> all;
        private final Set<Layer> layers = EnumSet.noneOf(Layer.class);
        private final Map<Key, List<BakedQuad>> sorted = new HashMap<>();
        private final boolean occlusion;

        Ready(List<Quad> all) {
            this.all = List.copyOf(all);
            boolean occluded = all.isEmpty();
            for (Quad quad : all) {
                layers.add(quad.layer());
                sorted.computeIfAbsent(new Key(quad.layer(), quad.cull()), key -> new ArrayList<>()).add(quad.quad());
                sorted.computeIfAbsent(new Key(null, quad.cull()), key -> new ArrayList<>()).add(quad.quad());
                occluded |= quad.occlusion();
            }
            occlusion = occluded;
        }

        public List<Quad> all() {
            return all;
        }

        public Set<Layer> layers() {
            return layers;
        }

        /** The quads of one layer, or of every layer for {@code null}, that belong to a side, or to none for {@code null}. */
        public List<BakedQuad> quads(Layer layer, Direction side) {
            return sorted.getOrDefault(new Key(layer, side), List.of());
        }

        public boolean occlusion() {
            return occlusion;
        }
    }

    protected LookModel(Baked baked) {
        this.baked = baked;
    }

    public static Baked bake(LookSpec spec, ModelBaker baker, Function<Material, TextureAtlasSprite> sprites, SpriteAlpha alpha) {
        Map<ResourceLocation, TextureAtlasSprite> textures = new HashMap<>();
        Map<BlockLook.Model, List<Quad>> models = new HashMap<>();
        for (ResourceLocation texture : spec.textures()) {
            textures.put(texture, sprite(sprites, texture));
        }
        for (ResourceLocation model : spec.models()) {
            for (int x = 0; x < 4; x++) {
                for (int y = 0; y < 4; y++) {
                    BakedModel turned = baker.bake(model, BlockModelRotation.by(x * 90, y * 90));
                    if (turned != null) {
                        models.put(new BlockLook.Model(model, x, y), quads(turned, alpha));
                    }
                }
            }
        }
        return new Baked(textures, models, sprite(sprites, spec.particle()), alpha);
    }

    @SuppressWarnings("deprecation")
    private static TextureAtlasSprite sprite(Function<Material, TextureAtlasSprite> sprites, ResourceLocation texture) {
        return sprites.apply(new Material(InventoryMenu.BLOCK_ATLAS, texture));
    }

    @SuppressWarnings("deprecation")
    private static List<Quad> quads(BakedModel model, SpriteAlpha alpha) {
        List<Quad> quads = new ArrayList<>();
        RandomSource random = RandomSource.create(42);
        boolean occlusion = model.useAmbientOcclusion();
        model.getQuads(null, null, random).forEach(quad -> quads.add(new Quad(quad, null, alpha.layer(quad), occlusion)));
        for (Direction side : Direction.values()) {
            random.setSeed(42);
            model.getQuads(null, side, random).forEach(quad -> quads.add(new Quad(quad, side, alpha.layer(quad), occlusion)));
        }
        return List.copyOf(quads);
    }

    /** The quads to draw for a look; nothing for {@code null}, which means the block entity has not arrived yet. */
    public final Ready ready(Object look) {
        if (!(look instanceof BlockLook known)) {
            return Ready.NOTHING;
        }
        Ready ready = cache.get(known);
        if (ready == null) {
            if (cache.size() >= CACHE_LIMIT) {
                cache.clear();
            }
            ready = new Ready(build(known));
            cache.put(known, ready);
        }
        return ready;
    }

    private List<Quad> build(BlockLook look) {
        List<Quad> quads = new ArrayList<>();
        for (BlockLook.Piece piece : look.pieces()) {
            if (piece instanceof BlockLook.Model model) {
                List<Quad> part = baked.models().get(new BlockLook.Model(model.model(), model.x(), model.y()));
                if (part == null) {
                    throw new IllegalArgumentException("Model " + model.model() + " was not given to BarelyCoreClient.blockLook");
                }
                if (model.dx() == 0 && model.dy() == 0 && model.dz() == 0) {
                    quads.addAll(part);
                } else {
                    moved(part, model, quads);
                }
            } else if (piece instanceof BlockLook.Cuboid cuboid && cuboid.box().hasVolume()) {
                for (BlockLook.Face face : cuboid.faces()) {
                    BakedQuad quad = quad(cuboid.box(), face);
                    quads.add(new Quad(quad, null, baked.alpha().layer(quad), true));
                }
            }
        }
        return quads;
    }

    private static void moved(List<Quad> part, BlockLook.Model model, List<Quad> into) {
        Vector3f by = new Vector3f(model.dx() / 16, model.dy() / 16, model.dz() / 16);
        for (int i = 0; i < model.x(); i++) {
            by.set(by.x, by.z, -by.y);
        }
        for (int i = 0; i < model.y(); i++) {
            by.set(-by.z, by.y, by.x);
        }
        // Moved away from the block's edge, or past it, so no neighbor hides a face.
        part.forEach(quad -> into.add(new Quad(moved(quad.quad(), by), null, quad.layer(), quad.occlusion())));
    }

    private static BakedQuad moved(BakedQuad quad, Vector3f by) {
        int[] vertices = quad.getVertices().clone();
        int stride = vertices.length / VERTICES;
        for (int i = 0; i < vertices.length; i += stride) {
            vertices[i] = Float.floatToRawIntBits(Float.intBitsToFloat(vertices[i]) + by.x);
            vertices[i + 1] = Float.floatToRawIntBits(Float.intBitsToFloat(vertices[i + 1]) + by.y);
            vertices[i + 2] = Float.floatToRawIntBits(Float.intBitsToFloat(vertices[i + 2]) + by.z);
        }
        return new BakedQuad(vertices, quad.getTintIndex(), quad.getDirection(), quad.getSprite(), quad.isShade());
    }

    private BakedQuad quad(PipeBox box, BlockLook.Face face) {
        TextureAtlasSprite sprite = baked.textures().get(face.texture());
        if (sprite == null) {
            throw new IllegalArgumentException("Texture " + face.texture() + " was not given to BarelyCoreClient.blockLook");
        }
        return BoxFaces.bake(new Vector3f((float) box.minX(), (float) box.minY(), (float) box.minZ()),
                new Vector3f((float) box.maxX(), (float) box.maxY(), (float) box.maxZ()),
                new float[] {face.u1(), face.v1(), face.u2(), face.v2()}, sprite, face.direction());
    }

    /** Without a place in the world there is no block entity to ask, so there is nothing to draw. */
    @Override
    public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random) {
        return List.of();
    }

    @Override
    public boolean useAmbientOcclusion() {
        return true;
    }

    @Override
    public boolean isGui3d() {
        return true;
    }

    @Override
    public boolean usesBlockLight() {
        return true;
    }

    @Override
    public boolean isCustomRenderer() {
        return false;
    }

    @Override
    public TextureAtlasSprite getParticleIcon() {
        return baked.particle();
    }

    @Override
    public ItemTransforms getTransforms() {
        return ItemTransforms.NO_TRANSFORMS;
    }

    @Override
    public ItemOverrides getOverrides() {
        return ItemOverrides.EMPTY;
    }
}
