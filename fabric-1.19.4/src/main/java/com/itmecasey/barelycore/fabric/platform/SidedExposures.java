package com.itmecasey.barelycore.fabric.platform;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiFunction;
import net.fabricmc.fabric.api.lookup.v1.block.BlockApiLookup;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * Every block entity storage Core exposes for one Fabric lookup, answered by a single fallback provider.
 *
 * <p>Fabric's {@code registerForBlockEntity} keeps one provider per block, so when two block entity types share a block
 * (a tall station whose halves are different types) only the first type's provider is ever asked, and a mod's own
 * provider for the same block would be dropped too. A fallback is asked after the block's own provider returns nothing,
 * and this one picks the providers by the block entity's type, first answer wins.
 */
final class SidedExposures<A> {
    private final Map<BlockEntityType<?>, List<BiFunction<BlockEntity, Direction, ? extends A>>> providers =
            new ConcurrentHashMap<>();

    SidedExposures(BlockApiLookup<A, Direction> lookup) {
        lookup.registerFallback((level, pos, state, entity, side) -> find(entity, side));
    }

    @SuppressWarnings("unchecked")
    <T extends BlockEntity> void add(BlockEntityType<T> type, BiFunction<? super T, Direction, ? extends A> provider) {
        providers.computeIfAbsent(type, key -> new CopyOnWriteArrayList<>())
                .add((entity, side) -> provider.apply((T) entity, side));
    }

    private A find(BlockEntity entity, Direction side) {
        if (entity == null) return null;
        List<BiFunction<BlockEntity, Direction, ? extends A>> found = providers.get(entity.getType());
        if (found == null) return null;
        for (var provider : found) {
            A result = provider.apply(entity, side);
            if (result != null) return result;
        }
        return null;
    }
}
