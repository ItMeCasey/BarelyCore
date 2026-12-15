package com.itmecasey.barelycore.fixture;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

/** A menu without slots that only carries the number the server sent when it opened. */
final class FixtureDataMenu extends AbstractContainerMenu {
    final int value;

    FixtureDataMenu(int containerId, int value) {
        super(FixtureMod.menu.type(), containerId);
        this.value = value;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }
}
