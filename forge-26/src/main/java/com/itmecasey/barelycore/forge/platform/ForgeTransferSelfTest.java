package com.itmecasey.barelycore.forge.platform;

import com.itmecasey.barelycore.api.compat.BarelyCoreEnergyStorage;
import com.itmecasey.barelycore.api.storage.BarelyCoreEnergyCapabilities;
import com.itmecasey.barelycore.internal.SelfTest;

/** Forge-specific transfer view checks executed during {@code runGameTestServer}. */
public final class ForgeTransferSelfTest {
    private ForgeTransferSelfTest() {}

    public static void run() {
        var defaultView = new ForgeStorageViews.EnergyStorageView(new BarelyCoreEnergyStorage() {
            @Override public int amount() { return 0; }
            @Override public int capacity() { return 100; }
            @Override public int insert(int amount, boolean simulate) { return amount; }
            @Override public int extract(int amount, boolean simulate) { return 0; }
        });
        final class ReceiveOnly implements BarelyCoreEnergyStorage, BarelyCoreEnergyCapabilities {
            @Override public int amount() { return 0; }
            @Override public int capacity() { return 100; }
            @Override public int insert(int amount, boolean simulate) { return amount; }
            @Override public int extract(int amount, boolean simulate) { return 0; }
            @Override public boolean canReceive() { return true; }
            @Override public boolean canExtract() { return false; }
        }
        var receiveOnlyView = new ForgeStorageViews.EnergyStorageView(new ReceiveOnly());
        SelfTest.check("forge_energy_capabilities",
                defaultView.canReceive() && defaultView.canExtract()
                        && receiveOnlyView.canReceive() && !receiveOnlyView.canExtract());
    }
}
