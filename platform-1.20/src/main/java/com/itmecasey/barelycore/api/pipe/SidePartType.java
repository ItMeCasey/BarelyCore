package com.itmecasey.barelycore.api.pipe;

import com.itmecasey.barelycore.internal.SidePartEvents;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

/**
 * A kind of part that sits on one side of a pipe, such as a bus or a terminal. Register each one while the mod is being
 * constructed, under an id that never changes, because worlds save it.
 */
public final class SidePartType {
    private static final Map<ResourceLocation, SidePartType> ALL = new ConcurrentHashMap<>();

    private final ResourceLocation id;
    private final ResourceLocation network;
    private final Supplier<? extends Item> item;
    private final Supplier<? extends SidePart> factory;

    private SidePartType(ResourceLocation id, ResourceLocation network, Supplier<? extends Item> item, Supplier<? extends SidePart> factory) {
        this.id = Objects.requireNonNull(id, "id");
        this.network = Objects.requireNonNull(network, "network");
        this.item = Objects.requireNonNull(item, "item");
        this.factory = Objects.requireNonNull(factory, "factory");
    }

    /**
     * Registers a kind of part.
     *
     * @param network the network its pipe has to carry, such as {@link NetworkPipe#STORAGE}
     * @param item    the item that places it and that it drops
     * @param factory makes a new, empty part
     */
    public static SidePartType register(ResourceLocation id, ResourceLocation network, Supplier<? extends Item> item,
            Supplier<? extends SidePart> factory) {
        SidePartType type = new SidePartType(id, network, item, factory);
        if (ALL.putIfAbsent(id, type) != null) {
            throw new IllegalArgumentException("Side part registered twice: " + id);
        }
        SidePartEvents.install();
        return type;
    }

    /** The kind with this id, or {@code null} when the mod that adds it is not installed. */
    public static SidePartType byId(ResourceLocation id) {
        return ALL.get(id);
    }

    public ResourceLocation id() {
        return id;
    }

    public ResourceLocation network() {
        return network;
    }

    public Item item() {
        return item.get();
    }

    /** A new, empty part of this kind, on no pipe yet. */
    public SidePart create() {
        SidePart part = factory.get();
        part.type = this;
        return part;
    }

    @Override
    public String toString() {
        return id.toString();
    }
}
