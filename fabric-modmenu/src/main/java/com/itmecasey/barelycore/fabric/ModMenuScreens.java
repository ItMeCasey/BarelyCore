package com.itmecasey.barelycore.fabric;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.Screen;
import org.slf4j.LoggerFactory;

/** The config screens other mods gave Mod Menu. Only loaded when Mod Menu is installed. */
final class ModMenuScreens {
    private static Map<String, Function<Screen, Screen>> found;

    private ModMenuScreens() {}

    /** Read once: telling whether a mod has a screen means making it. */
    static Map<String, Function<Screen, Screen>> all() {
        if (found == null) {
            Map<String, ConfigScreenFactory<?>> factories = new HashMap<>();
            for (var entry : FabricLoader.getInstance().getEntrypointContainers("modmenu", ModMenuApi.class)) {
                String id = entry.getProvider().getMetadata().getId();
                try {
                    ModMenuApi api = entry.getEntrypoint();
                    factories.put(id, api.getModConfigScreenFactory());
                    api.getProvidedConfigScreenFactories().forEach(factories::putIfAbsent);
                } catch (RuntimeException | LinkageError broken) {
                    LoggerFactory.getLogger("barelycore").warn("Could not read the config screen of {}", id, broken);
                }
            }
            Map<String, Function<Screen, Screen>> usable = new HashMap<>();
            factories.forEach((id, factory) -> {
                try {
                    if (factory.create(null) != null) {
                        usable.put(id, factory::create);
                    }
                } catch (RuntimeException | LinkageError broken) {
                    LoggerFactory.getLogger("barelycore").warn("Could not open the config screen of {}", id, broken);
                }
            });
            found = usable;
        }
        return found;
    }
}
