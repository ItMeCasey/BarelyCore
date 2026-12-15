package com.itmecasey.barelycore.fabric;

import com.itmecasey.barelycore.internal.ConfigScreens;
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import java.util.HashMap;
import java.util.Map;

/**
 * Gives the mods that called {@code BarelyCoreClient.configScreen} a Config button in Mod Menu. Mod Menu loads this
 * only when it is installed, so it stays an optional dependency.
 */
public final class ModMenuHook implements ModMenuApi {
    @Override
    public Map<String, ConfigScreenFactory<?>> getProvidedConfigScreenFactories() {
        Map<String, ConfigScreenFactory<?>> factories = new HashMap<>();
        ConfigScreens.all().forEach((modId, factory) -> factories.put(modId, factory::apply));
        return factories;
    }
}
