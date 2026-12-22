package com.itmecasey.barelycore.api.client.overlay;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.WeakHashMap;
import java.util.function.BiFunction;
import java.util.function.Predicate;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.item.ItemDisplayContext;

/** Client-thread registry for overlays at positions supplied by a consuming mod. */
public final class BlockOverlays {
    private static final int ELEMENT_BUDGET = 128;
    private static final Map<ClientLevel, Map<Identifier, Definition>> LEVELS = new WeakHashMap<>();

    private BlockOverlays() {}

    public sealed interface Element permits Text, Item, Model, Bar, Texture, Outline, OutlineGroup {}
    public record Text(String value, double height, int color) implements Element {}
    /**
     * An upright item keeps its model axes on the world axes (model up is world up) whatever the overlay face;
     * otherwise the model lies in the plane of the face. The local offset is in the overlay's face space either way.
     */
    public record Item(Identifier id, double size, ItemDisplayContext displayContext, Vec3 localOffset, boolean upright) implements Element {
        public Item {
            Objects.requireNonNull(localOffset);
        }
        public Item(Identifier id, double size, ItemDisplayContext displayContext, Vec3 localOffset) {
            this(id, size, displayContext, localOffset, false);
        }
        public Item(Identifier id, double size, ItemDisplayContext displayContext) {
            this(id, size, displayContext, Vec3.ZERO);
        }
        /** Keeps the item-frame-facing behavior of the original overlay API. */
        public Item(Identifier id, double size) {
            this(id, size, ItemDisplayContext.FIXED, Vec3.ZERO);
        }
    }
    /**
     * An item model drawn as a block-sized object, also one that belongs to no item: {@code id} names the file
     * {@code assets/<namespace>/items/<path>.json}. Its axes and offset are the world's whatever the overlay face, and it
     * is seen from every side. Elements are asked for every frame, so an offset that changes with time moves it.
     *
     * @param size       1 is the size of a block
     * @param offset     from the middle of the block, in blocks
     * @param fullBright drawn as if lit; otherwise it takes the light of the block it hangs in
     */
    public record Model(Identifier id, double size, Vec3 offset, boolean fullBright) implements Element {
        public Model {
            Objects.requireNonNull(id);
            Objects.requireNonNull(offset);
        }
    }
    public record Texture(Identifier id, double width, double height, int color) implements Element {}
    public record Outline(int line, int fill) implements Element {}
    /** Positions are absolute. Connected groups draw only the exposed faces and silhouette. */
    public record OutlineGroup(Set<BlockPos> positions, int line, int fill, boolean connected) implements Element {
        public OutlineGroup {
            if (positions.size() > 128) throw new IllegalArgumentException("An outline group supports up to 128 blocks");
            positions = positions.stream().map(BlockPos::immutable).collect(Collectors.toUnmodifiableSet());
        }
    }
    public record Bar(double value, double maximum, double width, double height, int color, int background) implements Element {
        public double fraction() {
            return maximum > 0 && Double.isFinite(value) && Double.isFinite(maximum)
                    ? Math.clamp(value / maximum, 0, 1) : 0;
        }
    }

    /** A null face faces the camera. The selector can check a block ID, tag, or state. */
    public record Definition(BlockPos pos, Direction face, Vec3 offset, double range,
                             Predicate<BlockState> selector,
                             BiFunction<ClientLevel, BlockPos, List<Element>> elements) {
        public Definition {
            pos = Objects.requireNonNull(pos).immutable();
            Objects.requireNonNull(offset);
            Objects.requireNonNull(selector);
            Objects.requireNonNull(elements);
            if (!Double.isFinite(range) || range <= 0 || range > 128) {
                throw new IllegalArgumentException("Overlay range must be in (0, 128]");
            }
        }
    }

    public record Visible(BlockPos pos, Direction face, Vec3 offset, List<Element> elements) {}

    public static void put(ClientLevel level, Identifier id, Definition definition) {
        LEVELS.computeIfAbsent(Objects.requireNonNull(level), ignored -> new HashMap<>())
                .put(Objects.requireNonNull(id), Objects.requireNonNull(definition));
    }

    public static void remove(ClientLevel level, Identifier id) {
        var definitions = LEVELS.get(level);
        if (definitions != null) definitions.remove(id);
    }

    public static void clear(ClientLevel level) {
        LEVELS.remove(level);
    }

    public static List<Visible> visible(ClientLevel level, Vec3 camera) {
        var definitions = LEVELS.get(level);
        if (definitions == null) return List.of();
        var nearest = definitions.values().stream()
                .filter(def -> camera.distanceToSqr(Vec3.atCenterOf(def.pos())) <= def.range() * def.range())
                .sorted(Comparator.comparingDouble(def -> camera.distanceToSqr(Vec3.atCenterOf(def.pos()))))
                .toList();
        List<Visible> result = new ArrayList<>();
        int remaining = ELEMENT_BUDGET;
        for (var def : nearest) {
            if (remaining == 0) break;
            if (!level.getChunkSource().hasChunk(def.pos().getX() >> 4, def.pos().getZ() >> 4) || !def.selector().test(level.getBlockState(def.pos()))) continue;
            var elements = def.elements().apply(level, def.pos());
            int count = Math.min(remaining, elements.size());
            if (count == 0) continue;
            result.add(new Visible(def.pos(), def.face(), def.offset(), List.copyOf(elements.subList(0, count))));
            remaining -= count;
        }
        return List.copyOf(result);
    }
}
