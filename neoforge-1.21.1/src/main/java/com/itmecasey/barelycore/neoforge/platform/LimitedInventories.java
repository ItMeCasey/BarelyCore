package com.itmecasey.barelycore.neoforge.platform;

import java.util.function.Function;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.wrapper.InvWrapper;
import net.neoforged.neoforge.items.wrapper.SidedInvWrapper;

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
                return limited(container, getStackInSlot(slot), stack, part -> super.insertItem(slot, part, simulate));
            }
        };
    }

    static SidedInvWrapper of(WorldlyContainer container, Direction side) {
        return new SidedInvWrapper(container, side) {
            @Override
            public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                return limited(container, getStackInSlot(slot), stack, part -> super.insertItem(slot, part, simulate));
            }
        };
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
