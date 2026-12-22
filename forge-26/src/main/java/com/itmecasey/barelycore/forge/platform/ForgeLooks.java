package com.itmecasey.barelycore.forge.platform;

import com.itmecasey.barelycore.internal.client.look.LookModel;
import com.itmecasey.barelycore.internal.client.look.LookSpec;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.resources.model.BlockStateModelLoader;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.world.level.block.state.BlockState;

/** Puts the look model in place of a block's own as block state files load; see the mixin that calls it. */
public final class ForgeLooks {
    private ForgeLooks() {
    }

    public static BlockStateModelLoader.LoadedModels add(BlockStateModelLoader.LoadedModels loaded) {
        Map<BlockState, BlockStateModel.UnbakedRoot> models = new IdentityHashMap<>(loaded.models());
        LookSpec.all().forEach((block, spec) -> {
            BlockStateModel.UnbakedRoot root = new Unbaked(spec).asRoot();
            block.getStateDefinition().getPossibleStates().forEach(state -> models.put(state, root));
        });
        return new BlockStateModelLoader.LoadedModels(models);
    }

    private record Unbaked(LookSpec spec) implements BlockStateModel.Unbaked {
        @Override
        public BlockStateModel bake(ModelBaker baker) {
            return new ForgeLookModel(LookModel.bake(spec, baker));
        }

        @Override
        public void resolveDependencies(Resolver resolver) {
            LookModel.resolve(spec, resolver);
        }
    }
}
