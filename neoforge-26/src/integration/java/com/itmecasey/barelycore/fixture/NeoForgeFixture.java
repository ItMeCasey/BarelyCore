package com.itmecasey.barelycore.fixture;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

@Mod(FixtureMod.ID)
public final class NeoForgeFixture {
    public NeoForgeFixture() {
        boolean client = FMLEnvironment.getDist() == Dist.CLIENT;
        FixtureMod.init(client, FMLPaths.CONFIGDIR.get());
        if (client) {
            NeoForge.EVENT_BUS.addListener((ItemTooltipEvent event) ->
                    FixtureClient.tooltip(event.getItemStack(), event.getToolTip()::add));
            NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) ->
                    FixtureClient.tick(net.minecraft.client.Minecraft.getInstance()));
        }
    }
}
