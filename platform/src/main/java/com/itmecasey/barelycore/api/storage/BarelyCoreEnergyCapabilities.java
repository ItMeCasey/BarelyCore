package com.itmecasey.barelycore.api.storage;

/**
 * Optional capability flags for a {@link com.itmecasey.barelycore.api.compat.BarelyCoreEnergyStorage} exposed via
 * {@link BarelyCoreStorages#exposeEnergyStorage}. On Forge, {@link #canReceive()} and {@link #canExtract()} are
 * forwarded to {@code IEnergyStorage}.
 */
public interface BarelyCoreEnergyCapabilities {
    default boolean canReceive() {
        return true;
    }

    default boolean canExtract() {
        return true;
    }
}
