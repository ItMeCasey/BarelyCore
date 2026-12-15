package com.itmecasey.barelycore.neoforge.platform;

import com.itmecasey.barelycore.api.config.BarelyCoreConfigs;
import net.neoforged.fml.config.ModConfig;

/** NeoForge's config types on Minecraft 1.21.1. */
final class ConfigTypes {
    private ConfigTypes() {
    }

    static ModConfig.Type of(BarelyCoreConfigs.Side side) {
        return switch (side) {
            case CLIENT -> ModConfig.Type.CLIENT;
            case LOCAL -> ModConfig.Type.COMMON;
            case SYNCED -> ModConfig.Type.SERVER;
        };
    }
}
