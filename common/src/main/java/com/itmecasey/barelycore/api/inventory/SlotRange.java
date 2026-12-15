package com.itmecasey.barelycore.api.inventory;

/** A half-open range of menu slot indices. */
public record SlotRange(int start, int end) {
    public SlotRange {
        if (start < 0) throw new IllegalArgumentException("Slot range start must be nonnegative");
        if (end < start) throw new IllegalArgumentException("Slot range end must not precede start");
    }

    public int size() {
        return end - start;
    }

    public boolean contains(int slot) {
        return slot >= start && slot < end;
    }
}
