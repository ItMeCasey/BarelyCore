package com.itmecasey.barelycore.forge.platform;

import com.itmecasey.barelycore.internal.LookData;
import com.itmecasey.barelycore.internal.client.look.LookModel;
import java.util.List;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.util.RandomSource;
import net.minecraftforge.client.model.data.ModelData;

/** Draws a block from the look its block entity hands over as model data. */
final class ForgeLookModel extends LookModel {
    ForgeLookModel(Baked baked) {
        super(baked);
    }

    @Override
    public void collectParts(RandomSource random, List<BlockStateModelPart> output, ModelData data) {
        output.addAll(parts(data.get(LookData.LOOK)));
    }
}
