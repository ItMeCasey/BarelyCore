package com.itmecasey.barelycore.neoforge.platform;

import com.itmecasey.barelycore.internal.LookData;
import com.itmecasey.barelycore.internal.client.look.LookModel;
import com.itmecasey.barelycore.internal.client.look.LookSpec;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelDebugName;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.standalone.StandaloneModelKey;
import net.neoforged.neoforge.client.model.standalone.UnbakedStandaloneModel;

/** Loads what block looks use as standalone models, then puts the look model in place of the block's own. */
@EventBusSubscriber(modid = "barelycore", value = Dist.CLIENT)
public final class NeoForgeLooks {
    private static final Map<Block, StandaloneModelKey<LookModel.Baked>> KEYS = new LinkedHashMap<>();

    private NeoForgeLooks() {
    }

    @SubscribeEvent
    public static void load(ModelEvent.RegisterStandalone event) {
        KEYS.clear();
        LookSpec.all().forEach((block, spec) -> {
            StandaloneModelKey<LookModel.Baked> key = new StandaloneModelKey<>(() -> "barelycore:look/" + block);
            KEYS.put(block, key);
            event.register(key, new UnbakedStandaloneModel<>() {
                @Override
                public LookModel.Baked bake(ModelBaker baker, ModelDebugName name) {
                    return LookModel.bake(spec, baker);
                }

                @Override
                public void resolveDependencies(Resolver resolver) {
                    LookModel.resolve(spec, resolver);
                }
            });
        });
    }

    @SubscribeEvent
    public static void place(ModelEvent.ModifyBakingResult event) {
        KEYS.forEach((block, key) -> {
            LookModel.Baked baked = event.getBakingResult().standaloneModels().get(key);
            if (baked != null) {
                Model model = new Model(baked);
                block.getStateDefinition().getPossibleStates().forEach(state -> event.getBakingResult().blockStateModels().put(state, model));
            }
        });
    }

    private static final class Model extends LookModel {
        private Model(Baked baked) {
            super(baked);
        }

        private record Key(Object look, Model model) {
        }

        @Override
        public Object createGeometryKey(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random) {
            return new Key(level.getModelData(pos).get(LookData.LOOK), this);
        }

        @Override
        public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random,
                List<BlockStateModelPart> parts) {
            parts.addAll(parts(level.getModelData(pos).get(LookData.LOOK)));
        }
    }
}
