package com.itmecasey.barelycore.forge.platform;

import com.itmecasey.barelycore.internal.LookData;
import com.itmecasey.barelycore.internal.client.look.LookModel;
import java.util.List;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

/** Draws a block from the look its block entity hands over as model data. */
final class ForgeLookModel extends LookModel {
    ForgeLookModel(Baked baked) {
        super(baked);
    }

    @Override
    public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random,
            List<BlockStateModelPart> output) {
        output.addAll(parts(level.getModelData(pos).get(LookData.LOOK)));
    }
}
