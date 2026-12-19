package com.itmecasey.barelycore.api.entity;

import com.itmecasey.barelycore.api.registration.BarelyCoreRegistrations;
import com.itmecasey.barelycore.internal.platform.Platform;
import java.util.Objects;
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
