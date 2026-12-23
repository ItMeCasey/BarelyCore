package com.itmecasey.barelycore.api.look;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** A block entity that clients get a copy of: when its chunk is sent, and again after every {@code sendBlockUpdated}. */
public abstract class SyncedBlockEntity extends BlockEntity {
    protected SyncedBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /**
     * What clients get, which they read with {@code loadAdditional}. By default everything the block entity saves; override
     * it to leave out what players should not see or do not need.
     */
    protected void saveForClients(CompoundTag output, HolderLookup.Provider registries) {
        saveAdditional(output, registries);
    }

    @Override
    public final CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag output = new CompoundTag();
        saveForClients(output, registries);
        if (output.isEmpty()) {
            // The game does not load an empty tag, and the client would keep what it had.
            output.putBoolean("barelycore:empty", true);
        }
        return output;
    }

    @Override
    public final Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
