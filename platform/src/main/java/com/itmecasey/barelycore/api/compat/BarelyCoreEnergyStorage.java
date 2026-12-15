package com.itmecasey.barelycore.api.compat;

/**
 * An energy store on any loader. One unit is one Forge Energy on NeoForge and one Team Reborn Energy on Fabric. With
 * {@code simulate} nothing changes and the result says what would have happened.
 */
public interface BarelyCoreEnergyStorage {
    int amount();

    int capacity();

    /** Returns how much was accepted. */
    int insert(int amount, boolean simulate);

    /** Returns how much was taken. */
    int extract(int amount, boolean simulate);
}
