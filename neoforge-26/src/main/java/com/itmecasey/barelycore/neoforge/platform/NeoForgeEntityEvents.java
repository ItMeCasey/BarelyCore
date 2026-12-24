package com.itmecasey.barelycore.neoforge.platform;

import com.itmecasey.barelycore.internal.EntityHooks;
import com.itmecasey.barelycore.internal.LootAdditions;
import net.minecraft.world.InteractionResult;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.LootTableLoadEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.BabyEntitySpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Passes NeoForge's entity and loot table events to the listeners of mods. */
public final class NeoForgeEntityEvents {
    private NeoForgeEntityEvents() {}

    public static void install() {
        NeoForge.EVENT_BUS.addListener(EntityJoinLevelEvent.class, event -> EntityHooks.join(event.getEntity()));
        NeoForge.EVENT_BUS.addListener(PlayerInteractEvent.EntityInteract.class, event -> {
            if (EntityHooks.interact(event.getEntity(), event.getHand(), event.getTarget())) {
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.SUCCESS);
            }
        });
        NeoForge.EVENT_BUS.addListener(BabyEntitySpawnEvent.class,
                event -> EntityHooks.bred(event.getChild(), event.getParentA(), event.getParentB()));
        NeoForge.EVENT_BUS.addListener(LivingDropsEvent.class, event -> event.getDrops()
                .addAll(EntityHooks.drops(event.getEntity(), event.getSource(), event.getDrops())));
        NeoForge.EVENT_BUS.addListener(LootTableLoadEvent.class,
                event -> LootAdditions.apply(event.getName(), pool -> event.getTable().addPool(pool.build())));
    }
}
