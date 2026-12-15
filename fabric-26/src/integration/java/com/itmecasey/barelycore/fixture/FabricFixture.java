package com.itmecasey.barelycore.fixture;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;

public final class FabricFixture implements ModInitializer {
    @Override
    public void onInitialize() {
        var loader = FabricLoader.getInstance();
        FixtureMod.init(loader.getEnvironmentType() == EnvType.CLIENT, loader.getConfigDir());
    }
}
