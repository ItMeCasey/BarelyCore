package com.itmecasey.barelycore.api.registration;

import com.itmecasey.barelycore.internal.Ids;
import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import com.itmecasey.barelycore.internal.platform.Platform;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;

/**
 * Registers content through the loader's own registry path. Call while the mod is being constructed; the returned
 * supplier gives the object once the loader has registered it.
 */
public final class BarelyCoreRegistrations {
    private BarelyCoreRegistrations() {}

    /** An entry with a namespace and path; the factory gets the full ID, for item and block properties. */
    public record Entry<T>(String namespace, String path, Function<ResourceLocation, ? extends T> factory) {
        public Entry {
            ResourceIds.resource(namespace, path);
            Objects.requireNonNull(factory, "factory");
        }

        public ResourceLocation id() {
            return Ids.of(namespace, path);
        }
    }

    public static <T, I extends T> Supplier<I> register(String modId, ResourceKey<? extends Registry<T>> registry,
            String path, Function<ResourceLocation, ? extends I> factory) {
        ResourceIds.resource(modId, path);
        Objects.requireNonNull(registry, "registry");
        Objects.requireNonNull(factory, "factory");
        return Platform.get().register(modId, registry, path, factory);
    }

    /** A block entity type for these blocks, made the way the loader allows; register it like anything else. */
    public static <T extends BlockEntity> BlockEntityType<T> blockEntityType(
            BiFunction<BlockPos, BlockState, ? extends T> factory, Block... blocks) {
        Objects.requireNonNull(factory, "factory");
        if (blocks.length == 0) throw new IllegalArgumentException("A block entity type needs a block");
        return Platform.get().blockEntityType(factory, Set.of(blocks));
    }

    /** Registers a batch, rejecting duplicate IDs before anything is registered. */
    public static <T> List<Supplier<T>> registerAll(ResourceKey<? extends Registry<T>> registry, Iterable<Entry<T>> entries) {
        Objects.requireNonNull(registry, "registry");
        List<Entry<T>> validated = new ArrayList<>();
        Set<ResourceLocation> ids = new HashSet<>();
        for (Entry<T> entry : Objects.requireNonNull(entries, "entries")) {
            Objects.requireNonNull(entry, "entry");
            if (!ids.add(entry.id())) throw new IllegalArgumentException("Duplicate registry ID: " + entry.id());
            validated.add(entry);
        }
        List<Supplier<T>> result = new ArrayList<>(validated.size());
        for (Entry<T> entry : validated) {
            result.add(Platform.get().<T, T>register(entry.namespace(), registry, entry.path(), entry.factory()));
        }
        return List.copyOf(result);
    }
}
