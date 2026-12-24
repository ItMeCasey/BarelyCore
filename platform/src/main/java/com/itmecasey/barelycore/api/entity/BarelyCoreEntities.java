package com.itmecasey.barelycore.api.entity;

import com.itmecasey.barelycore.api.registration.BarelyCoreRegistrations;
import com.itmecasey.barelycore.internal.platform.Platform;
import com.itmecasey.barelycore.internal.EntityHooks;
import com.mojang.serialization.Codec;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnPlacementType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * What a mob needs besides its entity type, which is registered through {@link BarelyCoreRegistrations}. Call while the
 * mod is being constructed. Renderers and model layers are in {@code BarelyCoreClient}.
 */
public final class BarelyCoreEntities {
    private BarelyCoreEntities() {}

    /** Data kept on an entity, saved with it and known to the players who can see it. */
    public interface Data<T> {
        /** The value, or null when the entity has none. */
        T get(Entity entity);

        /** Stores the value. Call on the server. */
        void set(Entity entity, T value);
    }

    @FunctionalInterface
    public interface Interaction {
        /** True when the mod handled the click, so vanilla does not also act. */
        boolean interact(Player player, InteractionHand hand, Entity target);
    }

    @FunctionalInterface
    public interface Breeding {
        /** {@code child} is about to join the world, or null when the parents produce no entity directly. */
        void bred(AgeableMob child, Mob first, Mob second);
    }

    @FunctionalInterface
    public interface Drops {
        /** May change the stacks in {@code drops}; returns further item entities to drop. */
        List<ItemEntity> drops(LivingEntity entity, DamageSource source, Collection<ItemEntity> drops);
    }

    public static <T> Data<T> data(String modId, String name, Codec<T> codec,
            StreamCodec<? super RegistryFriendlyByteBuf, T> sync) {
        return Platform.get().entityData(Objects.requireNonNull(modId, "modId"), Objects.requireNonNull(name, "name"),
                Objects.requireNonNull(codec, "codec"), Objects.requireNonNull(sync, "sync"));
    }

    /** An entity was added to a world, on the server. */
    public static void onJoin(Consumer<Entity> listener) {
        EntityHooks.JOIN.add(Objects.requireNonNull(listener, "listener"));
    }

    /** A player used an item or an empty hand on an entity, on both sides. */
    public static void onInteract(Interaction listener) {
        EntityHooks.INTERACT.add(Objects.requireNonNull(listener, "listener"));
    }

    public static void onBred(Breeding listener) {
        EntityHooks.BRED.add(Objects.requireNonNull(listener, "listener"));
    }

    /** A living entity is dropping its death loot, on the server. */
    public static void onDrops(Drops listener) {
        EntityHooks.DROPS.add(Objects.requireNonNull(listener, "listener"));
    }

    /**
     * Lets the mob spawn naturally in the listed biomes (ids, or tags with {@code #}). Only Fabric needs this: NeoForge
     * and Forge take a biome modifier file, and do nothing here.
     */
    public static <T extends Mob> void naturalSpawn(Supplier<EntityType<T>> type, List<String> biomes, int weight,
            int minGroup, int maxGroup) {
        Platform.get().naturalSpawn(Objects.requireNonNull(type, "type"), Objects.requireNonNull(biomes, "biomes"),
                weight, minGroup, maxGroup);
    }

    /** Default attributes of a living entity. Every living entity type needs them. */
    public static <T extends LivingEntity> void attributes(Supplier<? extends EntityType<T>> type,
            Supplier<AttributeSupplier.Builder> attributes) {
        Platform.get().entityAttributes(Objects.requireNonNull(type, "type"), Objects.requireNonNull(attributes, "attributes"));
    }

    /** Where and under which rule the mob spawns naturally. Which biomes it spawns in is data. */
    public static <T extends Mob> void spawnPlacement(Supplier<EntityType<T>> type, SpawnPlacementType placement,
            Heightmap.Types heightmap, SpawnPlacements.SpawnPredicate<T> rule) {
        Platform.get().spawnPlacement(Objects.requireNonNull(type, "type"), Objects.requireNonNull(placement, "placement"),
                Objects.requireNonNull(heightmap, "heightmap"), Objects.requireNonNull(rule, "rule"));
    }

    /**
     * Registers a spawn egg for the mob. The colors are used on the Minecraft versions that tint spawn eggs; on 26.x the
     * egg looks like the item model the mod supplies.
     */
    public static Supplier<Item> spawnEgg(String modId, String name, Supplier<? extends EntityType<? extends Mob>> type,
            int baseColor, int spotColor) {
        Objects.requireNonNull(type, "type");
        return BarelyCoreRegistrations.<Item, Item>register(modId, Registries.ITEM, name, id -> new SpawnEggItem(
                new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id))
                        .<TypedEntityData<EntityType<?>>>delayedComponent(DataComponents.ENTITY_DATA,
                                context -> TypedEntityData.<EntityType<?>>of(type.get(), new CompoundTag()))));
    }
}
