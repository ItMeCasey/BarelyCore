package com.itmecasey.barelycore.forge;

import com.itmecasey.barelycore.internal.ConfigCommand;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.ModList;

/** Registers {@code /config} and {@code /modconfig} for every mod with a config screen in the mod list. */
public final class ForgeConfigCommand {
    private ForgeConfigCommand() {}

    public static void install() {
        MinecraftForge.EVENT_BUS.addListener((RegisterClientCommandsEvent event) -> ConfigCommand.register(
                event.getDispatcher(), ForgeConfigCommand::targets, (source, message) -> source.sendFailure(message)));
    }

    private static List<ConfigCommand.Target> targets() {
        return ModList.get().getMods().stream().flatMap(mod -> ConfigScreenHandler.getScreenFactoryFor(mod).stream()
                .map(factory -> new ConfigCommand.Target(mod.getModId(), mod.getDisplayName(),
                        parent -> factory.apply(Minecraft.getInstance(), parent))))
                .toList();
    }
}
