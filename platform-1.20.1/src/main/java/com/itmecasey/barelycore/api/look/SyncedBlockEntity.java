package com.itmecasey.barelycore.api.look;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A block entity that clients get a copy of: when its chunk is sent, and again after every {@code sendBlockUpdated}.
 *
 * <p>Save and load through {@link #saveAdditional(CompoundTag, HolderLookup.Provider)} and {@link #loadAdditional}, which
 * have the same names and arguments as the game's own on newer versions.
 */
public abstract class SyncedBlockEntity extends BlockEntity {
    /** The game's own registries, for a block entity that is loaded before it is in a level. */
    private static final RegistryAccess BUILT_IN = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    protected SyncedBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    private HolderLookup.Provider registries() {
        return level == null ? BUILT_IN : level.registryAccess();
    }

    protected void saveAdditional(CompoundTag output, HolderLookup.Provider registries) {
    }

    protected void loadAdditional(CompoundTag input, HolderLookup.Provider registries) {
    }

    @Override
    protected void saveAdditional(CompoundTag output) {
        super.saveAdditional(output);
        saveAdditional(output, registries());
    }

    @Override
    public void load(CompoundTag input) {
        super.load(input);
        loadAdditional(input, registries());
    }

    /**
     * What clients get, which they read with {@code loadAdditional}. By default everything the block entity saves; override
     * it to leave out what players should not see or do not need.
     */
    protected void saveForClients(CompoundTag output, HolderLookup.Provider registries) {
        saveAdditional(output);
    }

    @Override
    public final CompoundTag getUpdateTag() {
        CompoundTag output = new CompoundTag();
        saveForClients(output, registries());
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
