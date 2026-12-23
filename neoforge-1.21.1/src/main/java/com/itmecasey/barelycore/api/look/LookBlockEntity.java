package com.itmecasey.barelycore.api.look;

import com.itmecasey.barelycore.internal.LookData;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;

/**
 * A block entity that decides what its block looks like. Give the block to
 * {@code BarelyCoreClient.blockLook} on the client; its block state file only supplies the break particles.
 *
 * <p>Call {@link #lookChanged()} at the end of {@code loadAdditional} and after every change the player can see. The
 * client gets what {@link #saveForClients} writes, which is everything the block entity saves unless you override it.
 */
public abstract class LookBlockEntity extends SyncedBlockEntity {
    protected LookBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** What the block looks like now. Called on the client's main thread; the result is read by the chunk threads. */
    public abstract BlockLook look();

    /** On the server: saves and sends the contents to players nearby. On the client: draws the block again. */
    public final void lookChanged() {
        if (level == null) {
            return;
        }
        BlockState state = getBlockState();
        if (level.isClientSide()) {
            requestModelDataUpdate();
            level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_IMMEDIATE);
        } else {
            setChanged();
            level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_ALL);
        }
    }

    @Override
    public final ModelData getModelData() {
        return ModelData.builder().with(LookData.LOOK, look()).build();
    }
}
