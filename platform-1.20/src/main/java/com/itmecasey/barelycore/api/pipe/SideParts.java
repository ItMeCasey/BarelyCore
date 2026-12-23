package com.itmecasey.barelycore.api.pipe;

import com.itmecasey.barelycore.api.look.BlockLook;
import com.itmecasey.barelycore.api.storage.BarelyCoreStorages;
import com.itmecasey.barelycore.internal.Reach;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** The parts on one pipe, at most one per side. A part of a mod that is not installed keeps its side and its data. */
public final class SideParts {
    private static final String ID = "id";
    private static final String DATA = "data";
    /** How far off a box a click may be, in pixels; click points sit on the surface. */
    private static final double NEAR = 0.05;

    private final SidePartHost host;
    private final Map<Direction, SidePart> parts = new EnumMap<>(Direction.class);
    private final Map<Direction, CompoundTag> unknown = new EnumMap<>(Direction.class);

    public SideParts(SidePartHost host) {
        this.host = host;
    }

    SidePartHost host() {
        return host;
    }

    /** The part on a side, or {@code null}. */
    public SidePart get(Direction side) {
        return parts.get(side);
    }

    /** Whether a side is taken, by a part or by the data of one whose mod is missing. */
    public boolean occupied(Direction side) {
        return parts.containsKey(side) || unknown.containsKey(side);
    }

    public boolean isEmpty() {
        return parts.isEmpty() && unknown.isEmpty();
    }

    /** The parts there are, in side order. The list does not change when parts do. */
    public List<SidePart> all() {
        return List.copyOf(parts.values());
    }

    /** Puts a part on a free side. It may already hold contents. */
    public void add(Direction side, SidePart part) {
        if (occupied(side)) {
            throw new IllegalStateException("There is already a part on the " + side + " side");
        }
        part.owner = this;
        part.side = side;
        parts.put(side, part);
        if (onServer()) {
            part.attached();
            BarelyCoreStorages.changed((BlockEntity) host);
        }
        host.partsChanged();
    }

    /** Takes a part off and drops what is in it. The part's own item is up to the caller. */
    public SidePart remove(Direction side) {
        SidePart part = parts.get(side);
        if (part == null) {
            return null;
        }
        if (onServer()) {
            part.contents(this::drop);
            part.detached();
        }
        parts.remove(side);
        if (onServer()) {
            BarelyCoreStorages.changed((BlockEntity) host);
        }
        host.partsChanged();
        return part;
    }

    /**
     * The whole pipe is going: drops what is in every part. Call it from the block's {@code onRemove} when the block really
     * changes, before {@code super}. The parts stay in their places, so {@link #items} still answers when the game works
     * out the drops afterwards.
     */
    public void removeAll() {
        if (!onServer()) {
            return;
        }
        for (SidePart part : all()) {
            part.contents(this::drop);
            part.detached();
        }
    }

    /**
     * Offers the {@link SidePart#container} of every part on its side, through the loader's item lookup. Call it once for the
     * pipe's block entity type while the mod is being constructed.
     */
    public static <T extends BlockEntity & SidePartHost> void exposeItems(Supplier<? extends BlockEntityType<T>> pipe) {
        BarelyCoreStorages.exposeItems(pipe, (entity, side) -> {
            SidePart part = side == null ? null : entity.parts().get(side);
            return part == null ? null : part.container();
        });
    }

    /** The items of the parts themselves, for the pipe's drops. */
    public void items(Consumer<ItemStack> into) {
        parts.values().forEach(part -> into.accept(part.item()));
    }

    /** Drops a stack at the pipe. */
    public void drop(ItemStack stack) {
        BlockEntity entity = (BlockEntity) host;
        BlockPos pos = entity.getBlockPos();
        if (!stack.isEmpty() && entity.getLevel() != null) {
            Containers.dropItemStack(entity.getLevel(), pos.getX(), pos.getY(), pos.getZ(), stack);
        }
    }

    public void tick(ServerLevel level) {
        for (SidePart part : all()) {
            if (!part.removed()) {
                part.tick(level);
            }
        }
    }

    /** Tells each part once its pipe is in a loaded chunk. Call it on the first server tick or on load. */
    public void loaded() {
        if (onServer()) {
            all().forEach(SidePart::attached);
        }
    }

    public void neighborChanged() {
        if (onServer()) {
            all().forEach(SidePart::neighborChanged);
        }
    }

    public List<BlockLook.Piece> look() {
        List<BlockLook.Piece> pieces = new ArrayList<>();
        parts.values().forEach(part -> pieces.addAll(part.look()));
        return pieces;
    }

    /** The outline and click boxes of every part, where they are. */
    public List<PipeBox> boxes() {
        List<PipeBox> boxes = new ArrayList<>();
        parts.values().forEach(part -> boxes.addAll(boxesOf(part)));
        return boxes;
    }

    private static List<PipeBox> boxesOf(SidePart part) {
        PipeFace face = PipeFace.byIndex(part.side().get3DDataValue());
        return part.boxes().stream().map(box -> box.turnedTo(face)).toList();
    }

    /** The part at a point in the world, such as where a player clicked, or {@code null}. */
    public SidePart at(Vec3 point) {
        Vec3 local = point.subtract(Vec3.atLowerCornerOf(((BlockEntity) host).getBlockPos())).scale(16);
        SidePart nearest = null;
        double best = NEAR;
        for (SidePart part : parts.values()) {
            for (PipeBox box : boxesOf(part)) {
                double distance = box.distanceTo(local.x, local.y, local.z);
                if (distance < best) {
                    best = distance;
                    nearest = part;
                }
            }
        }
        return nearest;
    }

    /** The part a player is looking at on this pipe, or {@code null}. */
    public SidePart lookedAt(Player player) {
        HitResult hit = player.pick(Reach.blocks(player) + 1, 1, false);
        return hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK
                && block.getBlockPos().equals(((BlockEntity) host).getBlockPos()) ? at(hit.getLocation()) : null;
    }

    /** Opens the part at a clicked point. Call it from the block's use on both sides; {@code true} means the click was used. */
    public boolean use(Player player, Vec3 point) {
        SidePart part = at(point);
        if (part == null) {
            return false;
        }
        return !(player instanceof ServerPlayer server) || part.open(server);
    }

    /** The signal the part on {@code side} gives to the block there. */
    public int signal(Direction side) {
        SidePart part = parts.get(side);
        return part == null ? 0 : part.signal();
    }

    public void save(CompoundTag output, HolderLookup.Provider registries) {
        parts.forEach((side, part) -> {
            CompoundTag data = new CompoundTag();
            part.save(data, registries);
            output.put(side.getSerializedName(), child(part, data));
        });
        unknown.forEach((side, data) -> output.put(side.getSerializedName(), data.copy()));
    }

    public void load(CompoundTag input, HolderLookup.Provider registries) {
        read(input, registries, false);
    }

    /** What clients need to draw the parts, without what is in them. */
    public void saveLook(CompoundTag output, HolderLookup.Provider registries) {
        parts.forEach((side, part) -> {
            CompoundTag data = new CompoundTag();
            part.saveLook(data, registries);
            output.put(side.getSerializedName(), child(part, data));
        });
    }

    public void loadLook(CompoundTag input, HolderLookup.Provider registries) {
        read(input, registries, true);
    }

    private static CompoundTag child(SidePart part, CompoundTag data) {
        CompoundTag child = new CompoundTag();
        child.putString(ID, part.type().id().toString());
        child.put(DATA, data);
        return child;
    }

    private void read(CompoundTag input, HolderLookup.Provider registries, boolean look) {
        Map<Direction, SidePart> before = new EnumMap<>(parts);
        parts.clear();
        unknown.clear();
        for (Direction side : Direction.values()) {
            if (!input.contains(side.getSerializedName(), Tag.TAG_COMPOUND)) {
                continue;
            }
            CompoundTag child = input.getCompound(side.getSerializedName());
            ResourceLocation id = ResourceLocation.tryParse(child.getString(ID));
            SidePartType type = id == null ? null : SidePartType.byId(id);
            if (type == null) {
                unknown.put(side, child.copy());
                continue;
            }
            SidePart part = before.get(side);
            if (part == null || part.type() != type) {
                part = type.create();
            }
            part.owner = this;
            part.side = side;
            parts.put(side, part);
            CompoundTag data = child.getCompound(DATA);
            if (look) {
                part.loadLook(data, registries);
            } else {
                part.load(data, registries);
            }
        }
    }

    private boolean onServer() {
        return ((BlockEntity) host).getLevel() instanceof ServerLevel;
    }
}
