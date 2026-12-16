package com.itmecasey.barelycore.neoforge.platform;

import com.itmecasey.barelycore.api.config.BarelyCoreConfigs;
import java.nio.file.Path;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.fml.config.ConfigTracker;
import net.neoforged.fml.config.ModConfig;

/** NeoForge's config types on Minecraft 1.21.1. */
final class ConfigTypes {
    /** The folder in a world whose files override the synced configs in the config folder. */
    static final LevelResource WORLD_FOLDER = new LevelResource("serverconfig");

    private ConfigTypes() {
    }

    static void reload(Path configFolder, Path worldFolder) {
        ConfigTracker.INSTANCE.unloadConfigs(ModConfig.Type.SERVER);
        ConfigTracker.INSTANCE.loadConfigs(ModConfig.Type.SERVER, configFolder, worldFolder);
    }

    static ModConfig.Type of(BarelyCoreConfigs.Side side) {
        return switch (side) {
            case CLIENT -> ModConfig.Type.CLIENT;
            case LOCAL -> ModConfig.Type.COMMON;
            case SYNCED -> ModConfig.Type.SERVER;
        };
    }
}
