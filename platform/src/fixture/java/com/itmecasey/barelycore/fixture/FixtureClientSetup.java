package com.itmecasey.barelycore.fixture;

import com.itmecasey.barelycore.api.client.BarelyCoreClient;
import net.minecraft.client.KeyMapping;

/** Client registrations, made only through the BarelyCore API. */
final class FixtureClientSetup {
    static final KeyMapping KEY = new KeyMapping("key.barelycore_fixture.test", com.mojang.blaze3d.platform.InputConstants.KEY_F13,
            KeyMapping.Category.MISC);
    static boolean keyPressed;

    private FixtureClientSetup() {}

    static void register() {
        // One factory object for two menus: 26.4 keeps screens in a registry that refuses a value twice
        net.minecraft.client.gui.screens.MenuScreens.ScreenConstructor<FixtureDataMenu, FixtureDataScreen> factory =
                FixtureDataScreen::new;
        BarelyCoreClient.screen(FixtureMod.menu, factory);
        BarelyCoreClient.screen(FixtureMod.secondMenu, factory);
        BarelyCoreClient.keyMapping(KEY, client -> keyPressed = true);
    }
}
