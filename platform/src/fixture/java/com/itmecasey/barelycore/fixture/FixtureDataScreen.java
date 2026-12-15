package com.itmecasey.barelycore.fixture;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

final class FixtureDataScreen extends AbstractContainerScreen<FixtureDataMenu> {
    FixtureDataScreen(FixtureDataMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }
}
