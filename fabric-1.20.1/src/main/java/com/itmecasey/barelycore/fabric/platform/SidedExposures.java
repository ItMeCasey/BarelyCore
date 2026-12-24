package com.itmecasey.barelycore.fabric.platform;

import com.itmecasey.barelycore.internal.Events;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiFunction;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.lookup.v1.block.BlockApiLookup;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.Container;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * Every block entity storage Core exposes for one Fabric lookup, answered by a single provider per block.
 *
 * <p>Fabric's {@code registerForBlockEntity} keeps one provider per block, so when two block entity types share a block
 * (a tall station whose halves are different types) only the first type's provider is ever asked. This one is registered
 * once for each block of an exposed type and picks the providers by the block entity's type, first answer wins. It is a
 * block provider, not only a fallback, because Fabric API's own fallback for container block entities (an unsided,
 * unlimited inventory view) is registered first and would otherwise answer before Core's. Blocks are claimed when a server
 * starts or a client joins one, and only those without a provider, so one a mod registered itself stays. The fallback covers the rest.
 */
final class SidedExposures<A> {
    private final Map<BlockEntityType<?>, List<BiFunction<BlockEntity, Direction, ? extends A>>> providers =
            new ConcurrentHashMap<>();
    private final Set<Block> claimed = ConcurrentHashMap.newKeySet();
    private final BlockApiLookup<A, Direction> lookup;
    private final A closed;
    private volatile boolean started;

    /** {@code closed} answers for a container whose side is not exposed, which Fabric would otherwise open; null for none. */
    SidedExposures(BlockApiLookup<A, Direction> lookup, A closed) {
        this.lookup = lookup;
        this.closed = closed;
        lookup.registerFallback((level, pos, state, entity, side) -> find(entity, side));
        ServerLifecycleEvents.SERVER_STARTING.register(server -> start());
        Events.CLIENT_JOIN.add(this::start); // a client asks the lookups too
    }

    private void start() {
        started = true;
        providers.keySet().forEach(this::claim);
    }

    @SuppressWarnings("unchecked")
    <T extends BlockEntity> void add(BlockEntityType<T> type, BiFunction<? super T, Direction, ? extends A> provider) {
        providers.computeIfAbsent(type, key -> new CopyOnWriteArrayList<>())
                .add((entity, side) -> provider.apply((T) entity, side));
        if (started) claim(type);
    }

    private void claim(BlockEntityType<?> type) {
        for (Block block : BuiltInRegistries.BLOCK) {
            if (type.isValid(block.defaultBlockState()) && claimed.add(block) && lookup.getProvider(block) == null) {
                lookup.registerForBlocks((level, pos, state, entity, side) -> find(entity, side), block);
            }
        }
    }

    private A find(BlockEntity entity, Direction side) {
        if (entity == null) return null;
        List<BiFunction<BlockEntity, Direction, ? extends A>> found = providers.get(entity.getType());
        if (found == null) return null;
        for (var provider : found) {
            A result = provider.apply(entity, side);
            if (result != null) return result;
        }
        return entity instanceof Container ? closed : null;
    }
}
