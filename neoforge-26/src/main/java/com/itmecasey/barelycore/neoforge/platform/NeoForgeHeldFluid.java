package com.itmecasey.barelycore.neoforge.platform;

import com.itmecasey.barelycore.api.compat.BarelyCoreFluidStack;
import com.itmecasey.barelycore.internal.HeldComponents;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.transfer.ItemAccessResourceHandler;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;

/** An item's tank, stored in Core's fluid component. */
final class NeoForgeHeldFluid extends ItemAccessResourceHandler<FluidResource> {
    private final Item item;
    private final int capacity;

    NeoForgeHeldFluid(ItemAccess access, int capacity) {
        super(access, 1);
        this.item = access.getResource().getItem();
        this.capacity = capacity;
    }

    private static BarelyCoreFluidStack stored(ItemResource resource) {
        return resource.toStack(1).getOrDefault(HeldComponents.FLUID.get(), BarelyCoreFluidStack.EMPTY);
    }

    @Override
    protected FluidResource getResourceFrom(ItemResource resource, int index) {
        var fluid = resource.is(item) ? stored(resource) : BarelyCoreFluidStack.EMPTY;
        return fluid.isEmpty() ? FluidResource.EMPTY : FluidResource.of(fluid.fluid(), fluid.components());
    }

    @Override
    protected int getAmountFrom(ItemResource resource, int index) {
        return resource.is(item) ? Math.min(stored(resource).amount(), capacity) : 0;
    }

    @Override
    protected ItemResource update(ItemResource resource, int index, FluidResource fluid, int amount) {
        if (!resource.is(item)) return ItemResource.EMPTY;
        var stack = resource.toStack(1);
        if (amount <= 0 || fluid.isEmpty()) {
            stack.remove(HeldComponents.FLUID.get());
        } else {
            stack.set(HeldComponents.FLUID.get(),
                    new BarelyCoreFluidStack(fluid.getFluid(), fluid.getComponentsPatch(), amount));
        }
        return ItemResource.of(stack);
    }

    @Override
    protected int getCapacity(int index, FluidResource fluid) {
        return capacity;
    }
}
