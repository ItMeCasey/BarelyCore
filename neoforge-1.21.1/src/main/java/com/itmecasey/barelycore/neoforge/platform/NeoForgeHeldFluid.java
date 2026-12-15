package com.itmecasey.barelycore.neoforge.platform;

import com.itmecasey.barelycore.api.compat.BarelyCoreFluidStack;
import com.itmecasey.barelycore.api.compat.BarelyCoreNeoForge;
import com.itmecasey.barelycore.internal.HeldComponents;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;

/** An item's tank, stored in Core's fluid component. */
final class NeoForgeHeldFluid implements IFluidHandlerItem {
    private final ItemStack container;
    private final int capacity;

    NeoForgeHeldFluid(ItemStack container, int capacity) {
        this.container = container;
        this.capacity = capacity;
    }

    private BarelyCoreFluidStack stored() {
        return container.getOrDefault(HeldComponents.FLUID.get(), BarelyCoreFluidStack.EMPTY);
    }

    private void store(BarelyCoreFluidStack fluid) {
        if (fluid.isEmpty()) container.remove(HeldComponents.FLUID.get());
        else container.set(HeldComponents.FLUID.get(), fluid);
    }

    @Override
    public ItemStack getContainer() {
        return container;
    }

    @Override
    public int getTanks() {
        return 1;
    }

    @Override
    public FluidStack getFluidInTank(int tank) {
        return BarelyCoreNeoForge.toNeoForge(stored());
    }

    @Override
    public int getTankCapacity(int tank) {
        return capacity;
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack) {
        return true;
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        if (container.getCount() != 1 || resource.isEmpty()) return 0;
        var held = stored();
        var offer = BarelyCoreNeoForge.fromNeoForge(resource);
        if (!held.isEmpty() && (held.fluid() != offer.fluid() || !held.components().equals(offer.components()))) return 0;
        int accepted = Math.min(offer.amount(), capacity - held.amount());
        if (accepted > 0 && action.execute()) {
            store(new BarelyCoreFluidStack(offer.fluid(), offer.components(), held.amount() + accepted));
        }
        return Math.max(0, accepted);
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        if (resource.isEmpty() || !FluidStack.isSameFluidSameComponents(getFluidInTank(0), resource)) return FluidStack.EMPTY;
        return drain(resource.getAmount(), action);
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        var held = stored();
        int taken = Math.min(maxDrain, held.amount());
        if (container.getCount() != 1 || taken <= 0 || held.isEmpty()) return FluidStack.EMPTY;
        var result = new BarelyCoreFluidStack(held.fluid(), held.components(), taken);
        if (action.execute()) store(new BarelyCoreFluidStack(held.fluid(), held.components(), held.amount() - taken));
        return BarelyCoreNeoForge.toNeoForge(result);
    }
}
