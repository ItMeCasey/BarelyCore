package com.itmecasey.barelycore.fabric.platform;

import java.util.List;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.item.InventoryStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.CombinedStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;

/**
 * The loader's container storage, holding pipes to {@link Container#getMaxStackSize} of the item as hoppers are.
 * Some Fabric API versions only look at the item's own stack size, and overfill a slot that takes fewer of it.
 */
final class LimitedInventories {
    private LimitedInventories() {
    }

    static Storage<ItemVariant> of(Container container, Direction side) {
        InventoryStorage storage = InventoryStorage.of(container, side);
        List<SingleSlotStorage<ItemVariant>> slots = storage.getSlots().stream().map(slot -> limited(container, slot)).toList();
        return new CombinedStorage<>(slots);
    }

    private static SingleSlotStorage<ItemVariant> limited(Container container, SingleSlotStorage<ItemVariant> slot) {
        return new SingleSlotStorage<>() {
            @Override
            public long insert(ItemVariant resource, long maxAmount, TransactionContext transaction) {
                long room = container.getMaxStackSize(resource.toStack()) - slot.getAmount();
                return room <= 0 ? 0 : slot.insert(resource, Math.min(maxAmount, room), transaction);
            }

            @Override
            public long extract(ItemVariant resource, long maxAmount, TransactionContext transaction) {
                return slot.extract(resource, maxAmount, transaction);
            }

            @Override
            public boolean isResourceBlank() {
                return slot.isResourceBlank();
            }

            @Override
            public ItemVariant getResource() {
                return slot.getResource();
            }

            @Override
            public long getAmount() {
                return slot.getAmount();
            }

            @Override
            public long getCapacity() {
                return slot.getCapacity();
            }
        };
    }
}
