package com.itmecasey.barelycore.neoforge;

import com.itmecasey.barelycore.api.compat.BarelyCoreFluidStack;
import com.itmecasey.barelycore.api.compat.BarelyCoreFluidStorage;
import com.itmecasey.barelycore.api.compat.BarelyCoreItemStorage;
import com.itmecasey.barelycore.api.compat.BarelyCoreNeoForge;
import com.itmecasey.barelycore.internal.SelfTest;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.transfer.fluid.FluidStacksResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/** Runtime checks for the storage views, executed after Minecraft has bootstrapped registries. */
final class NeoForgeTransferSelfTest {
    private NeoForgeTransferSelfTest() {}

    static void run() {
        itemTransfers();
        fluidTransfers();
    }

    private static void itemTransfers() {
        BarelyCoreItemStorage storage = BarelyCoreNeoForge.items(new ItemStacksResourceHandler(2));
        ItemStack offer = new ItemStack(Items.STONE, 12);
        boolean simulation = storage.insert(offer, true).isEmpty() && storage.getStack(0).isEmpty();
        boolean inserted = storage.insert(offer, false).isEmpty() && storage.getStack(0).getCount() == 12;
        boolean extractionSimulation = storage.extract(0, 5, true).getCount() == 5 && storage.getStack(0).getCount() == 12;
        boolean extraction = storage.extract(0, 5, false).getCount() == 5 && storage.getStack(0).getCount() == 7;
        SelfTest.check("neoforge_item_transfer_transaction", simulation && inserted && extractionSimulation && extraction);
        // Inside a caller's transaction the transfer nests: nothing sticks unless the caller commits.
        boolean seenInside;
        try (Transaction outer = Transaction.openRoot()) {
            storage.insert(new ItemStack(Items.STONE, 3), false);
            seenInside = storage.getStack(0).getCount() == 10;
        }
        boolean rolledBack = storage.getStack(0).getCount() == 7;
        try (Transaction outer = Transaction.openRoot()) {
            storage.insert(new ItemStack(Items.STONE, 3), false);
            outer.commit();
        }
        SelfTest.check("neoforge_item_transfer_nested_transaction", seenInside && rolledBack && storage.getStack(0).getCount() == 10);
    }

    private static void fluidTransfers() {
        BarelyCoreFluidStorage storage = BarelyCoreNeoForge.fluids(new FluidStacksResourceHandler(1, 4000));
        BarelyCoreFluidStack offer = new BarelyCoreFluidStack(Fluids.WATER, 2000);
        boolean simulation = storage.insert(offer, true) == 2000 && storage.getStack(0).isEmpty();
        boolean committed = storage.insert(offer, false) == 2000 && storage.getStack(0).amount() == 2000;
        boolean extractionSimulation = storage.extract(0, 500, true).amount() == 500 && storage.getStack(0).amount() == 2000;
        boolean extraction = storage.extract(0, 500, false).amount() == 500 && storage.getStack(0).amount() == 1500;
        SelfTest.check("neoforge_fluid_transfer_transaction", simulation && committed && extractionSimulation && extraction);
    }
}
