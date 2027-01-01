package com.itmecasey.barelycore.neoforge.client;

import com.itmecasey.barelycore.internal.ConfigCommand;
import java.util.List;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

/** Registers {@code /config} and {@code /modconfig} for every mod with a config screen in the mod list. */
public final class NeoForgeConfigCommand {
    private NeoForgeConfigCommand() {}

    public static void install() {
        NeoForge.EVENT_BUS.addListener((RegisterClientCommandsEvent event) -> ConfigCommand.register(
                event.getDispatcher(), NeoForgeConfigCommand::targets, (source, message) -> source.sendFailure(message)));
    }

    private static List<ConfigCommand.Target> targets() {
        return ModList.get().getMods().stream().flatMap(mod -> IConfigScreenFactory.getForMod(mod).stream()
                .map(factory -> new ConfigCommand.Target(mod.getModId(), mod.getDisplayName(), parent -> factory
                        .createScreen(ModList.get().getModContainerById(mod.getModId()).orElseThrow(), parent))))
                .toList();
    }
}
