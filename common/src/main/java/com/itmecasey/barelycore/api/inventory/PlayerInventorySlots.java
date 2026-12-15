package com.itmecasey.barelycore.api.inventory;

/** Standard menu ranges for the 27-slot player inventory and 9-slot hotbar. */
public record PlayerInventorySlots(SlotRange inventory, SlotRange hotbar) {
    public PlayerInventorySlots {
        if (inventory == null) throw new NullPointerException("inventory");
        if (hotbar == null) throw new NullPointerException("hotbar");
        if (inventory.size() != 27) throw new IllegalArgumentException("Player inventory range must have 27 slots");
        if (hotbar.size() != 9) throw new IllegalArgumentException("Hotbar range must have 9 slots");
        if (inventory.end() != hotbar.start()) throw new IllegalArgumentException("Inventory and hotbar ranges must be adjacent");
    }

    public SlotRange all() {
        return new SlotRange(inventory.start(), hotbar.end());
    }

    /** Returns the complementary player range for shift-clicking between inventory and hotbar. */
    public SlotRange opposite(int sourceSlot) {
        if (inventory.contains(sourceSlot)) return hotbar;
        if (hotbar.contains(sourceSlot)) return inventory;
        throw new IllegalArgumentException("Source slot is outside the player inventory ranges: " + sourceSlot);
    }
}
