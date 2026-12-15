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
        BarelyCoreClient.screen(FixtureMod.menu, FixtureDataScreen::new);
        BarelyCoreClient.keyMapping(KEY, client -> keyPressed = true);
    }
}
