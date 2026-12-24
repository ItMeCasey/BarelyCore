package com.itmecasey.barelycore.forge.platform;

import java.util.function.Function;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.wrapper.InvWrapper;
import net.minecraftforge.items.wrapper.SidedInvWrapper;

/**
 * The loader's container wrappers, holding pipes to {@link Container#getMaxStackSize(ItemStack)} as hoppers are.
 * On their own they only look at the container's limit for any item, and overfill a slot that takes fewer of this one.
 */
final class LimitedInventories {
    private LimitedInventories() {
    }

    static InvWrapper of(Container container) {
        return new InvWrapper(container) {
            @Override
            public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                return changed(container, stack, simulate,
                        limited(container, getStackInSlot(slot), stack, part -> super.insertItem(slot, part, simulate)));
            }

            @Override
            public ItemStack extractItem(int slot, int amount, boolean simulate) {
                return taken(container, simulate, super.extractItem(slot, amount, simulate));
            }
        };
    }

    static SidedInvWrapper of(WorldlyContainer container, Direction side) {
        return new SidedInvWrapper(container, side) {
            @Override
            public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                return changed(container, stack, simulate,
                        limited(container, getStackInSlot(slot), stack, part -> super.insertItem(slot, part, simulate)));
            }

            @Override
            public ItemStack extractItem(int slot, int amount, boolean simulate) {
                return taken(container, simulate, super.extractItem(slot, amount, simulate));
            }
        };
    }

    /** The loader's wrappers write to the container without telling it, and a machine that redraws on change stays stale. */
    private static ItemStack changed(Container container, ItemStack offered, boolean simulate, ItemStack rest) {
        if (!simulate && rest.getCount() < offered.getCount()) container.setChanged();
        return rest;
    }

    private static ItemStack taken(Container container, boolean simulate, ItemStack out) {
        if (!simulate && !out.isEmpty()) container.setChanged();
        return out;
    }

    private static ItemStack limited(Container container, ItemStack held, ItemStack stack, Function<ItemStack, ItemStack> insert) {
        if (stack.isEmpty()) return stack;
        int room = container.getMaxStackSize(stack) - held.getCount();
        if (room >= stack.getCount()) return insert.apply(stack);
        if (room <= 0) return stack;
        ItemStack rest = insert.apply(stack.copyWithCount(room));
        return stack.copyWithCount(stack.getCount() - room + rest.getCount());
    }
}
