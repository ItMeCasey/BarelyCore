package com.itmecasey.barelycore.fabric;

import com.itmecasey.barelycore.internal.client.look.LookModel;
import com.itmecasey.barelycore.internal.client.look.LookSpec;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Puts the look model in place of a block's own as block state files load. */
final class FabricLooks {
    private FabricLooks() {
    }

    static void install() {
        ModelLoadingPlugin.register(context -> {
            Map<Block, BlockStateModel.UnbakedRoot> roots = new HashMap<>();
            LookSpec.all().forEach((block, spec) -> roots.put(block, new Unbaked(spec).asRoot()));
            context.modifyBlockModelOnLoad().register((model, state) -> roots.getOrDefault(state.state().getBlock(), model));
        });
    }

    private record Unbaked(LookSpec spec) implements BlockStateModel.Unbaked {
        @Override
        public BlockStateModel bake(ModelBaker baker) {
            return new Model(LookModel.bake(spec, baker));
        }

        @Override
        public void resolveDependencies(Resolver resolver) {
            LookModel.resolve(spec, resolver);
        }
    }

    private static final class Model extends LookModel {
        private Model(Baked baked) {
            super(baked);
        }

        private record Key(Object look, Model model) {
        }

        @Override
        public void emitQuads(QuadEmitter emitter, BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random,
                Predicate<Direction> cullTest) {
            parts(level.getBlockEntityRenderData(pos)).forEach(part -> part.emitQuads(emitter, cullTest));
        }

        @Override
        public Object createGeometryKey(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random) {
            return new Key(level.getBlockEntityRenderData(pos), this);
        }
    }
}
