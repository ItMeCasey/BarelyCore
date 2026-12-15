package com.itmecasey.barelycore.neoforge;

import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.ItemStackHandler;
import com.itmecasey.barelycore.api.compat.BarelyCoreFluidStack;
import com.itmecasey.barelycore.api.compat.BarelyCoreFluidStorage;
import com.itmecasey.barelycore.api.compat.BarelyCoreItemStorage;
import com.itmecasey.barelycore.api.compat.BarelyCoreNeoForge;
import com.itmecasey.barelycore.internal.SelfTest;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;

/** Runtime checks for the storage views, executed after Minecraft has bootstrapped registries. */
final class NeoForgeTransferSelfTest {
    private NeoForgeTransferSelfTest() {}

    static void run() {
        itemTransfers();
        fluidTransfers();
    }

    private static void itemTransfers() {
        BarelyCoreItemStorage storage = BarelyCoreNeoForge.items(new ItemStackHandler(2));
        ItemStack offer = new ItemStack(Items.STONE, 12);
        boolean simulation = storage.insert(offer, true).isEmpty() && storage.getStack(0).isEmpty();
        boolean inserted = storage.insert(offer, false).isEmpty() && storage.getStack(0).getCount() == 12;
        boolean extractionSimulation = storage.extract(0, 5, true).getCount() == 5 && storage.getStack(0).getCount() == 12;
        boolean extraction = storage.extract(0, 5, false).getCount() == 5 && storage.getStack(0).getCount() == 7;
        SelfTest.check("neoforge_item_transfer", simulation && inserted && extractionSimulation && extraction);
    }

    private static void fluidTransfers() {
        BarelyCoreFluidStorage storage = BarelyCoreNeoForge.fluids(new FluidTank(4000));
        BarelyCoreFluidStack offer = new BarelyCoreFluidStack(Fluids.WATER, 2000);
        boolean simulation = storage.insert(offer, true) == 2000 && storage.getStack(0).isEmpty();
        boolean committed = storage.insert(offer, false) == 2000 && storage.getStack(0).amount() == 2000;
        boolean extractionSimulation = storage.extract(0, 500, true).amount() == 500 && storage.getStack(0).amount() == 2000;
        boolean extraction = storage.extract(0, 500, false).amount() == 500 && storage.getStack(0).amount() == 1500;
        SelfTest.check("neoforge_fluid_transfer", simulation && committed && extractionSimulation && extraction);
    }
}
