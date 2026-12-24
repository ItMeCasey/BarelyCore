package com.itmecasey.barelycore.fabric.platform;

import com.itmecasey.barelycore.internal.EntityHooks;
import com.itmecasey.barelycore.internal.LootAdditions;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.world.InteractionResult;

/** Passes Fabric's entity and loot table events to the listeners of mods. Breeding and drops come from mixins. */
public final class FabricEntityEvents {
    private FabricEntityEvents() {}

    public static void install() {
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> EntityHooks.join(entity));
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) ->
                !player.isSpectator() && EntityHooks.interact(player, hand, entity)
                        ? InteractionResult.SUCCESS : InteractionResult.PASS);
        LootTableEvents.MODIFY.register((key, table, source, registries) ->
                LootAdditions.apply(key.identifier(), table::withPool));
    }
}
