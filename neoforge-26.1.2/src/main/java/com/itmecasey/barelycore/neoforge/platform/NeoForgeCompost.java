package com.itmecasey.barelycore.neoforge.platform;

import com.itmecasey.barelycore.internal.Compostables;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.datamaps.DataMapsUpdatedEvent;
import net.neoforged.neoforge.registries.datamaps.builtin.Compostable;
import net.neoforged.neoforge.registries.datamaps.builtin.NeoForgeDataMaps;

/** NeoForge's composter reads a data map, not Minecraft's list. Each reload builds the map anew, and an entry from a datapack wins. */
@EventBusSubscriber(modid = "barelycore")
final class NeoForgeCompost {
    private NeoForgeCompost() {
    }

    @SubscribeEvent
    static void dataMaps(DataMapsUpdatedEvent event) {
        if (event.getCause() != DataMapsUpdatedEvent.UpdateCause.SERVER_RELOAD || event.getRegistry() != BuiltInRegistries.ITEM) {
            return;
        }
        var chances = BuiltInRegistries.ITEM.getDataMap(NeoForgeDataMaps.COMPOSTABLES);
        Compostables.forEach((item, chance) -> BuiltInRegistries.ITEM.getResourceKey(item)
                .ifPresent(key -> chances.putIfAbsent(key, new Compostable(chance, false))));
    }
}
