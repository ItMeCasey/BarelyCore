package com.itmecasey.barelycore.api.pipe;

import com.itmecasey.barelycore.api.look.BlockLook;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/** One part on one side of a pipe, with its own contents and settings. It works, opens and breaks by itself. */
public abstract class SidePart {
    SidePartType type;
    SideParts owner;
    Direction side;

    public final SidePartType type() {
        return type;
    }

    /** The pipe it sits on, or {@code null} while it is on none. */
    public final SidePartHost host() {
        return owner == null ? null : owner.host();
    }

    /** The side of the pipe it sits on, which is also the way it faces. */
    public final Direction side() {
        return side;
    }

    public final Level level() {
        return owner == null ? null : ((BlockEntity) owner.host()).getLevel();
    }

    /** Where the pipe is. */
    public final BlockPos pos() {
        return ((BlockEntity) owner.host()).getBlockPos();
    }

    /** Whether it was taken off its pipe, or the pipe is gone; screens close when it is. */
    public final boolean removed() {
        return owner == null || owner.get(side) != this || ((BlockEntity) owner.host()).isRemoved();
    }

    /** What it looks like. Its boxes' textures and its models have to be given to {@code BarelyCoreClient.sidePartLook}. */
    public abstract List<BlockLook.Piece> look();

    /** Its boxes for the outline and for clicks, drawn at the bottom of the block; Core turns them to its side. */
    public abstract List<PipeBox> boxes();

    /** Runs every server tick while its chunk ticks. */
    public void tick(ServerLevel level) {
    }

    /** A player clicked it. Runs on the server; return whether it did something. */
    public boolean open(ServerPlayer player) {
        return false;
    }

    /** The block it faces changed, on the server. */
    public void neighborChanged() {
    }

    /** It was put on a pipe or loaded with one, on the server. */
    public void attached() {
    }

    /** It is leaving its pipe for good, on the server. Its contents have been dropped. */
    public void detached() {
    }

    /** The redstone signal it gives to the block it faces and to the blocks around it, 0 to 15. */
    public int signal() {
        return 0;
    }

    /**
     * What the block it faces, hoppers and pipes may put in or take out on that side, or {@code null} for nothing. A
     * {@code WorldlyContainer} is asked for {@link #side}. Give the same object each time.
     */
    public Container container() {
        return null;
    }

    /** Hands over everything stored in it and leaves it empty, for when it breaks. The part's own item is not included. */
    public void contents(Consumer<ItemStack> into) {
    }

    /** The item it drops when it breaks and gives when it is picked. */
    public ItemStack item() {
        return new ItemStack(type.item());
    }

    public void save(CompoundTag output, HolderLookup.Provider registries) {
    }

    public void load(CompoundTag input, HolderLookup.Provider registries) {
    }

    /** Only what {@link #look} needs, for clients. */
    public void saveLook(CompoundTag output, HolderLookup.Provider registries) {
    }

    public void loadLook(CompoundTag input, HolderLookup.Provider registries) {
    }

    /** Its contents or settings changed: the pipe has to be saved. */
    public final void changed() {
        if (owner != null) {
            ((BlockEntity) owner.host()).setChanged();
        }
    }

    /** What players see of it changed: saved, sent and drawn again. */
    public final void lookChanged() {
        if (owner != null) {
            owner.host().partsChanged();
        }
    }
}
