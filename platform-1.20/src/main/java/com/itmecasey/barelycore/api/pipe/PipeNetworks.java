package com.itmecasey.barelycore.api.pipe;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Where a mod that runs a network and a mod whose pipes carry it meet, so neither needs the other. The network's mod calls
 * {@link #provide} while it is being constructed; a pipe asks {@link #joins} what it can connect to and calls
 * {@link #changed} when its own connections change.
 */
public final class PipeNetworks {
    private static final Map<ResourceLocation, Provider> PROVIDERS = new ConcurrentHashMap<>();

    private PipeNetworks() {
    }

    /** What the mod behind a network answers. */
    public interface Provider {
        /** Whether a block that is not a {@link NetworkPipe} takes the network through its {@code side}. */
        boolean joins(Level level, BlockPos pos, Direction side);

        /** The items of the network that the block at {@code pos} is part of, on the server. */
        Items items(Level level, BlockPos pos);

        /** The pipe at {@code pos} joined or left something, so what is connected to what has to be looked up again. */
        void changed(Level level, BlockPos pos);
    }

    /** The items stored in one network, seen as a single inventory. Ask for a new one each time; do not keep it. */
    public interface Items {
        boolean online();

        /** Up to {@code max} of some stored item whose id passes, without taking it, or empty. */
        ItemStack peek(Predicate<ResourceLocation> item, int max);

        /** Takes out as much of {@code wanted} as there is, at most its count and one full stack. */
        ItemStack extract(ItemStack wanted);

        /** Stores a stack and returns what did not fit. With {@code simulate} nothing changes. */
        ItemStack insert(ItemStack stack, boolean simulate);

        /** Whether both are the same network. */
        boolean same(Items other);
    }

    public static void provide(ResourceLocation network, Provider provider) {
        if (PROVIDERS.putIfAbsent(Objects.requireNonNull(network, "network"), Objects.requireNonNull(provider, "provider")) != null) {
            throw new IllegalStateException("Pipe network provided twice: " + network);
        }
    }

    /** Whether the mod behind the network is installed. */
    public static boolean provided(ResourceLocation network) {
        return PROVIDERS.containsKey(network);
    }

    /** Whether the block at {@code pos}, a pipe or a machine, takes the network through its {@code side}. */
    public static boolean joins(ResourceLocation network, Level level, BlockPos pos, Direction side) {
        if (level.getBlockEntity(pos) instanceof NetworkPipe pipe) {
            return pipe.joins(network, side);
        }
        Provider provider = PROVIDERS.get(network);
        return provider != null && provider.joins(level, pos, side);
    }

    /** The items of the network that the block at {@code pos} is part of, or {@code null} when its mod is not installed. */
    public static Items items(ResourceLocation network, Level level, BlockPos pos) {
        Provider provider = PROVIDERS.get(network);
        return provider == null ? null : provider.items(level, pos);
    }

    /** Call it on the server when the pipe at {@code pos} that carries the network is placed, removed, or joins something else than before. */
    public static void changed(ResourceLocation network, Level level, BlockPos pos) {
        Provider provider = PROVIDERS.get(network);
        if (provider != null) {
            provider.changed(level, pos);
        }
    }
}
