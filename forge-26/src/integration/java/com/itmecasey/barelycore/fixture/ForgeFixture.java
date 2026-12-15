package com.itmecasey.barelycore.fixture;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;

@Mod(FixtureMod.ID)
public final class ForgeFixture {
    public ForgeFixture() {
        boolean client = FMLEnvironment.dist == Dist.CLIENT;
        FixtureMod.init(client, FMLPaths.CONFIGDIR.get());
        if (client) {
            ItemTooltipEvent.BUS.addListener((ItemTooltipEvent event) ->
                    FixtureClient.tooltip(event.getItemStack(), event.getToolTip()::add));
            TickEvent.ClientTickEvent.Post.BUS.addListener((TickEvent.ClientTickEvent.Post event) ->
                    FixtureClient.tick(net.minecraft.client.Minecraft.getInstance()));
        }
    }
}
