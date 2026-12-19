package com.itmecasey.barelycore.api.compat;

/**
 * A block's fluid storage on any loader, in millibuckets. The storage behind it decides which tanks accept what. With
 * {@code simulate} nothing changes and the result says what would have happened.
 */
public interface BarelyCoreFluidStorage {
    int size();

    /**
     * The most a tank can hold, in millibuckets, or -1 when the storage does not know (the loader layer then probes with
     * {@link #insert}). Storages with a fixed size should answer it so tooltips show the real size even when the tank is empty.
     */
    default int capacity(int tank) {
        return -1;
    }

    /** What a tank holds; {@link BarelyCoreFluidStack#EMPTY} when it is empty. */
    BarelyCoreFluidStack getStack(int tank);

    /** Inserts into any tank that accepts the fluid; returns the amount accepted. */
    int insert(BarelyCoreFluidStack stack, boolean simulate);

    /** Extracts up to {@code amount} from one tank; returns what was taken. */
    BarelyCoreFluidStack extract(int tank, int amount, boolean simulate);
}
