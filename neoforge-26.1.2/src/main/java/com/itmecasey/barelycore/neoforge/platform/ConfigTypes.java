package com.itmecasey.barelycore.neoforge.platform;

import com.itmecasey.barelycore.api.config.BarelyCoreConfigs;
import net.neoforged.fml.config.ModConfig;

/** NeoForge's config types on Minecraft 26.1.2. */
final class ConfigTypes {
    private ConfigTypes() {}

    static ModConfig.Type of(BarelyCoreConfigs.Side side) {
        return switch (side) {
            case LOCAL -> ModConfig.Type.COMMON;
            case CLIENT -> ModConfig.Type.CLIENT;
            case SYNCED -> ModConfig.Type.SERVER;
        };
    }
}
