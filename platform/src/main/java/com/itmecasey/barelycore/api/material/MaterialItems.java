package com.itmecasey.barelycore.api.material;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;

/**
 * Creates and registers ordinary Minecraft items described by material metadata. Block forms
 * ({@link MaterialForm#isBlock()}) are not plain items; the mod registers their Block and BlockItem itself.
 */
public final class MaterialItems {
    private MaterialItems() {}

    /** Creates one plain item with the registry key required by Minecraft 26.3. */
    public static Item create(MaterialItem material) {
        return create(material, ignored -> new Item.Properties());
    }

    /** Creates an item with caller-selected properties and the registry key required by Minecraft 26.3. */
    public static Item create(MaterialItem material, Function<MaterialItem, Item.Properties> propertiesFactory) {
        Objects.requireNonNull(material, "material");
        Objects.requireNonNull(propertiesFactory, "propertiesFactory");
        Identifier id = Identifier.fromNamespaceAndPath(material.namespace(), material.id());
        if (material.form().isBlock()) {
            throw new IllegalArgumentException(id + " is a block form: register a Block and its BlockItem instead of a plain item");
        }
        Item.Properties properties = Objects.requireNonNull(propertiesFactory.apply(material), "item properties");
        properties.setId(ResourceKey.create(Registries.ITEM, id));
        return new Item(properties);
    }

    /** Creates and registers each item, validating duplicate IDs before invoking the registrar. */
    public static void registerAll(Iterable<MaterialItem> materials, BiConsumer<Identifier, Item> registrar) {
        registerAll(materials, ignored -> new Item.Properties(), registrar);
    }

    /** Creates and registers a batch with caller-selected properties, validating duplicate IDs first. */
    public static void registerAll(Iterable<MaterialItem> materials,
            Function<MaterialItem, Item.Properties> propertiesFactory, BiConsumer<Identifier, Item> registrar) {
        Objects.requireNonNull(materials, "materials");
        Objects.requireNonNull(propertiesFactory, "propertiesFactory");
        Objects.requireNonNull(registrar, "registrar");
        List<MaterialItem> validated = new ArrayList<>();
        Set<Identifier> ids = new HashSet<>();
        for (MaterialItem material : materials) {
            Objects.requireNonNull(material, "material");
            Identifier id = Identifier.fromNamespaceAndPath(material.namespace(), material.id());
            if (!ids.add(id)) throw new IllegalArgumentException("Duplicate material item ID: " + id);
            validated.add(material);
        }
        for (MaterialItem material : validated) {
            Identifier id = Identifier.fromNamespaceAndPath(material.namespace(), material.id());
            registrar.accept(id, create(material, propertiesFactory));
        }
    }
}
