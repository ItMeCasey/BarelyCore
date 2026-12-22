package com.itmecasey.barelycore.forge.platform;

import net.minecraftforge.common.MinecraftForge;
import com.itmecasey.barelycore.api.compat.BarelyCoreFluidStack;
import com.itmecasey.barelycore.api.compat.BarelyCoreForge;
import com.itmecasey.barelycore.api.storage.BarelyCoreHeld;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraftforge.fluids.capability.wrappers.FluidBucketWrapper;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;

/** Item energy and fluid, stored in Core's data components and offered as Forge capabilities. */
public final class ForgeHeld {
    private record Energy(Supplier<? extends Item> item, int capacity, int maxInsert, int maxExtract) {}

    private record Tank(Supplier<? extends Item> item, int capacity) {}

    private static final List<Energy> ENERGY = new ArrayList<>();
    private static final List<Tank> TANKS = new ArrayList<>();

    private ForgeHeld() {}

    public static void install() {
        MinecraftForge.EVENT_BUS.addGenericListener(ItemStack.class, ForgeHeld::attach);
    }

    static synchronized void energy(Supplier<? extends Item> item, int capacity, int maxInsert, int maxExtract) {
        ENERGY.add(new Energy(item, capacity, maxInsert, maxExtract));
    }

    static synchronized void fluid(Supplier<? extends Item> item, int capacity) {
        TANKS.add(new Tank(item, capacity));
    }

    private static synchronized void attach(AttachCapabilitiesEvent<ItemStack> event) {
        if (!(event.getObject() instanceof ItemStack stack)) return;
        for (Energy energy : ENERGY) {
            if (stack.is(energy.item().get())) {
                event.addCapability(ResourceLocation.fromNamespaceAndPath("barelycore", "energy"),
                        provider(ForgeCapabilities.ENERGY, energyOf(stack, energy)));
            }
        }
        for (Tank tank : TANKS) {
            if (stack.is(tank.item().get())) {
                event.addCapability(ResourceLocation.fromNamespaceAndPath("barelycore", "fluid"),
                        provider(ForgeCapabilities.FLUID_HANDLER_ITEM, tankOf(stack, tank.capacity())));
            }
        }
        // Forge for this version leaves vanilla-style buckets without a fluid handler.
        if (stack.getItem() instanceof BucketItem || stack.is(Items.MILK_BUCKET)) {
            event.addCapability(ResourceLocation.fromNamespaceAndPath("barelycore", "bucket_fluid"),
                    new FluidBucketWrapper(stack));
        }
    }

    private static <T> ICapabilityProvider provider(Capability<T> offered, T handler) {
        LazyOptional<T> value = LazyOptional.of(() -> handler);
        return new ICapabilityProvider() {
            @Override
            public <C> LazyOptional<C> getCapability(Capability<C> capability, Direction side) {
                return offered.orEmpty(capability, value);
            }
        };
    }

    private static IEnergyStorage energyOf(ItemStack stack, Energy limits) {
        return new IEnergyStorage() {
            @Override
            public int receiveEnergy(int amount, boolean simulate) {
                int stored = BarelyCoreHeld.energy(stack);
                int taken = Math.max(0, Math.min(amount, Math.min(limits.maxInsert(), limits.capacity() - stored)));
                if (taken > 0 && !simulate) BarelyCoreHeld.setEnergy(stack, stored + taken);
                return taken;
            }

            @Override
            public int extractEnergy(int amount, boolean simulate) {
                int stored = BarelyCoreHeld.energy(stack);
                int taken = Math.max(0, Math.min(amount, Math.min(limits.maxExtract(), stored)));
                if (taken > 0 && !simulate) BarelyCoreHeld.setEnergy(stack, stored - taken);
                return taken;
            }

            @Override
            public int getEnergyStored() {
                return BarelyCoreHeld.energy(stack);
            }

            @Override
            public int getMaxEnergyStored() {
                return limits.capacity();
            }

            @Override
            public boolean canExtract() {
                return limits.maxExtract() > 0;
            }

            @Override
            public boolean canReceive() {
                return limits.maxInsert() > 0;
            }
        };
    }

    private static IFluidHandlerItem tankOf(ItemStack stack, int capacity) {
        return new IFluidHandlerItem() {
            @Override
            public ItemStack getContainer() {
                return stack;
            }

            @Override
            public int getTanks() {
                return 1;
            }

            @Override
            public FluidStack getFluidInTank(int index) {
                return BarelyCoreForge.toForge(BarelyCoreHeld.fluid(stack));
            }

            @Override
            public int getTankCapacity(int index) {
                return capacity;
            }

            @Override
            public boolean isFluidValid(int index, FluidStack offered) {
                return !offered.isEmpty();
            }

            @Override
            public int fill(FluidStack resource, FluidAction action) {
                BarelyCoreFluidStack offer = BarelyCoreForge.fromForge(resource);
                BarelyCoreFluidStack held = BarelyCoreHeld.fluid(stack);
                if (offer.isEmpty()) return 0;
                if (!held.isEmpty() && (held.fluid() != offer.fluid() || !held.components().equals(offer.components()))) {
                    return 0;
                }
                int accepted = Math.max(0, Math.min(offer.amount(), capacity - held.amount()));
                if (accepted > 0 && !action.simulate()) {
                    BarelyCoreHeld.setFluid(stack,
                            new BarelyCoreFluidStack(offer.fluid(), offer.components(), held.amount() + accepted));
                }
                return accepted;
            }

            @Override
            public FluidStack drain(FluidStack resource, FluidAction action) {
                if (resource.isEmpty() || !getFluidInTank(0).isFluidEqual(resource)) return FluidStack.EMPTY;
                return drain(resource.getAmount(), action);
            }

            @Override
            public FluidStack drain(int maxDrain, FluidAction action) {
                BarelyCoreFluidStack held = BarelyCoreHeld.fluid(stack);
                int taken = Math.max(0, Math.min(maxDrain, held.amount()));
                if (taken == 0) return FluidStack.EMPTY;
                if (!action.simulate()) {
                    BarelyCoreHeld.setFluid(stack,
                            new BarelyCoreFluidStack(held.fluid(), held.components(), held.amount() - taken));
                }
                return BarelyCoreForge.toForge(new BarelyCoreFluidStack(held.fluid(), held.components(), taken));
            }
        };
    }
}
