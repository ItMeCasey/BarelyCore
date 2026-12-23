package com.itmecasey.barelycore.fabric;

import com.itmecasey.barelycore.internal.client.look.LookModel;
import com.itmecasey.barelycore.internal.client.look.LookSpec;
import com.itmecasey.barelycore.internal.client.look.SpriteAlpha;
import java.util.Collection;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.renderer.v1.RendererAccess;
import net.fabricmc.fabric.api.renderer.v1.material.BlendMode;
import net.fabricmc.fabric.api.renderer.v1.material.RenderMaterial;
import net.fabricmc.fabric.api.renderer.v1.render.RenderContext;
import net.fabricmc.fabric.api.util.TriState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;

/** Gives every state of a block with a look the look model, in place of its block state file. */
final class FabricLooks {
    private FabricLooks() {
    }

    static void install() {
        ModelLoadingPlugin.register(context -> LookSpec.all().forEach((block, spec) -> {
            Unbaked model = new Unbaked(spec);
            context.registerBlockStateResolver(block, states ->
                    block.getStateDefinition().getPossibleStates().forEach(state -> states.setModel(state, model)));
        }));
    }

    /** One for all states of a block, so it is baked once. */
    private static final class Unbaked implements UnbakedModel {
        private final LookSpec spec;
        private Model baked;

        private Unbaked(LookSpec spec) {
            this.spec = spec;
        }

        @Override
        public Collection<ResourceLocation> getDependencies() {
            return spec.models();
        }

        @Override
        public void resolveParents(Function<ResourceLocation, UnbakedModel> models) {
            spec.models().forEach(model -> models.apply(model).resolveParents(models));
        }

        @Override
        public synchronized BakedModel bake(ModelBaker baker, Function<Material, TextureAtlasSprite> sprites, ModelState state, ResourceLocation id) {
            if (baked == null) {
                baked = new Model(LookModel.bake(spec, baker, sprites, new SpriteAlpha()));
            }
            return baked;
        }
    }

    private static final class Model extends LookModel {
        private static final Map<Layer, RenderMaterial> SMOOTH = new EnumMap<>(Layer.class);
        private static final Map<Layer, RenderMaterial> FLAT = new EnumMap<>(Layer.class);

        private Model(Baked baked) {
            super(baked);
        }

        @Override
        public boolean isVanillaAdapter() {
            return false;
        }

        @Override
        public void emitBlockQuads(BlockAndTintGetter level, BlockState state, BlockPos pos, Supplier<RandomSource> random,
                RenderContext context) {
            var emitter = context.getEmitter();
            for (Quad quad : ready(level.getBlockEntityRenderData(pos)).all()) {
                emitter.fromVanilla(quad.quad(), material(quad), quad.cull());
                emitter.emit();
            }
        }

        private static RenderMaterial material(Quad quad) {
            var materials = quad.occlusion() ? SMOOTH : FLAT;
            synchronized (materials) {
                return materials.computeIfAbsent(quad.layer(), layer -> RendererAccess.INSTANCE.getRenderer().materialFinder()
                        .blendMode(switch (layer) {
                            case SOLID -> BlendMode.SOLID;
                            case CUTOUT -> BlendMode.CUTOUT;
                            case TRANSLUCENT -> BlendMode.TRANSLUCENT;
                        })
                        .ambientOcclusion(quad.occlusion() ? TriState.DEFAULT : TriState.FALSE).find());
            }
        }
    }
}
