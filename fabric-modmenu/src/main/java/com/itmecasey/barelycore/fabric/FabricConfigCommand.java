package com.itmecasey.barelycore.fabric;

import com.itmecasey.barelycore.internal.ConfigCommand;
import com.itmecasey.barelycore.internal.ConfigScreens;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.Screen;

/**
 * Registers {@code /config} and {@code /modconfig}: for the mods that called {@code BarelyCoreClient.configScreen}, and
 * with Mod Menu installed for every mod it has a screen for.
 */
public final class FabricConfigCommand {
    private FabricConfigCommand() {}

    public static void install() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registry) -> ConfigCommand.register(dispatcher,
                FabricConfigCommand::targets, (source, message) -> source.sendError(message)));
    }

    private static List<ConfigCommand.Target> targets() {
        FabricLoader loader = FabricLoader.getInstance();
        Map<String, Function<Screen, Screen>> screens = new LinkedHashMap<>();
        if (loader.isModLoaded("modmenu")) {
            screens.putAll(ModMenuScreens.all());
        }
        screens.putAll(ConfigScreens.all());
        return screens.entrySet().stream().map(screen -> new ConfigCommand.Target(screen.getKey(),
                loader.getModContainer(screen.getKey()).map(mod -> mod.getMetadata().getName()).orElse(screen.getKey()),
                screen.getValue())).toList();
    }
}
