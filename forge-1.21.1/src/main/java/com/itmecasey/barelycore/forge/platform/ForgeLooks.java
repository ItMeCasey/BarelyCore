package com.itmecasey.barelycore.forge.platform;

import com.itmecasey.barelycore.internal.Ids;
import com.itmecasey.barelycore.internal.LookData;
import com.itmecasey.barelycore.internal.client.look.LookModel;
import com.itmecasey.barelycore.internal.client.look.LookSpec;
import com.itmecasey.barelycore.internal.client.look.SpriteAlpha;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.ChunkRenderTypeSet;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.client.model.geometry.IGeometryBakingContext;
import net.minecraftforge.client.model.geometry.IGeometryLoader;
import net.minecraftforge.client.model.geometry.IUnbakedGeometry;
import net.minecraftforge.eventbus.api.IEventBus;

/** Loads what block looks use through a model of its own, then puts the look model in place of each block's own. */
final class ForgeLooks {
    /** {@code assets/barelycore/models/block/look.json}, which only names the loader below. */
    private static final ResourceLocation MODEL_ID = Ids.of("barelycore", "block/look");
    private static final ModelResourceLocation MODEL = new ModelResourceLocation(MODEL_ID, "standalone");

    private ForgeLooks() {
    }

    static void install(IEventBus modBus) {
        modBus.addListener((ModelEvent.RegisterGeometryLoaders event) ->
                event.register("look", (IGeometryLoader<Geometry>) (json, context) -> new Geometry(LookSpec.all())));
        modBus.addListener((ModelEvent.RegisterAdditional event) -> event.register(MODEL));
        modBus.addListener((ModelEvent.ModifyBakingResult event) -> {
            if (event.getModels().get(MODEL) instanceof Models models) {
                models.blocks.forEach((block, model) -> block.getStateDefinition().getPossibleStates().forEach(state ->
                        event.getModels().put(BlockModelShaper.stateToModelLocation(state), model)));
            }
        });
    }

    private record Geometry(Map<Block, LookSpec> specs) implements IUnbakedGeometry<Geometry> {
        @Override
        public void resolveParents(Function<ResourceLocation, UnbakedModel> models, IGeometryBakingContext context) {
            specs.values().forEach(spec -> spec.models().forEach(model -> models.apply(model).resolveParents(models)));
        }

        @Override
        public BakedModel bake(IGeometryBakingContext context, ModelBaker baker, Function<Material, TextureAtlasSprite> sprites,
                ModelState state, ItemOverrides overrides) {
            SpriteAlpha alpha = new SpriteAlpha();
            Map<Block, Model> blocks = new LinkedHashMap<>();
            specs.forEach((block, spec) -> blocks.put(block, new Model(LookModel.bake(spec, baker, sprites, alpha))));
            return new Models(blocks, new LookModel.Baked(Map.of(), Map.of(), sprites.apply(context.getMaterial("particle")), alpha));
        }
    }

    /** Carries the look models from baking to the event that places them. */
    private static final class Models extends LookModel {
        private final Map<Block, Model> blocks;

        private Models(Map<Block, Model> blocks, Baked nothing) {
            super(nothing);
            this.blocks = blocks;
        }
    }

    private static final class Model extends LookModel {
        private Model(Baked baked) {
            super(baked);
        }

        @Override
        public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random, ModelData data, RenderType layer) {
            Layer known = layer(layer);
            // No layer at all means every quad, as for the cracks of a block being broken.
            return layer != null && known == null ? List.of() : ready(data.get(LookData.LOOK)).quads(known, side);
        }

        @Override
        public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource random, ModelData data) {
            return ChunkRenderTypeSet.of(ready(data.get(LookData.LOOK)).layers().stream().map(Model::type).toList());
        }

        private static RenderType type(Layer layer) {
            return switch (layer) {
                case SOLID -> RenderType.solid();
                case CUTOUT -> RenderType.cutout();
                case TRANSLUCENT -> RenderType.translucent();
            };
        }

        private static Layer layer(RenderType type) {
            return type == RenderType.translucent() ? Layer.TRANSLUCENT : type == RenderType.cutout() ? Layer.CUTOUT
                    : type == RenderType.solid() ? Layer.SOLID : null;
        }
    }
}
