package com.itmecasey.barelycore.forge.platform;

import com.itmecasey.barelycore.internal.EntityHooks;
import com.itmecasey.barelycore.internal.LootAdditions;
import net.minecraft.world.InteractionResult;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.BabyEntitySpawnEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

/** Passes Forge's entity and loot table events to the listeners of mods. */
public final class ForgeEntityEvents {
    private ForgeEntityEvents() {}

    public static void install() {
        ForgeEntityData.install();
        EntityJoinLevelEvent.BUS.addListener((EntityJoinLevelEvent event) -> {
            EntityHooks.join(event.getEntity());
        });
        PlayerInteractEvent.EntityInteractSpecific.BUS.addListener((PlayerInteractEvent.EntityInteractSpecific event) -> {
            if (!EntityHooks.interact(event.getEntity(), event.getHand(), event.getTarget())) return false;
            event.setCancellationResult(InteractionResult.SUCCESS);
            return true;
        });
        BabyEntitySpawnEvent.BUS.addListener((BabyEntitySpawnEvent event) -> {
            EntityHooks.bred(event.getChild(), event.getParentA(), event.getParentB());
        });
        LivingDropsEvent.BUS.addListener((LivingDropsEvent event) -> {
            event.getDrops().addAll(EntityHooks.drops(event.getEntity(), event.getSource(), event.getDrops()));
        });
        LootTableLoadEvent.BUS.addListener((LootTableLoadEvent event) -> {
            LootAdditions.apply(event.getName(), pool -> event.getTable().addPool(pool.build()));
        });
    }
}
