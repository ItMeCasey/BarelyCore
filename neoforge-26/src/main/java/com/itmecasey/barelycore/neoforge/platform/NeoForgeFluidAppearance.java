package com.itmecasey.barelycore.neoforge.platform;

import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterFluidModelsEvent;
import net.neoforged.neoforge.client.fluid.FluidTintSources;

/** Gives every BarelyCore fluid the vanilla water textures in its tint. */
@EventBusSubscriber(modid = "barelycore", value = Dist.CLIENT)
public final class NeoForgeFluidAppearance {
    private NeoForgeFluidAppearance() {}

    @SubscribeEvent
    public static void register(RegisterFluidModelsEvent event) {
        for (var fluid : NeoForgePlatform.fluidsToDraw()) {
            var model = new FluidModel.Unbaked(
                    new Material(Identifier.withDefaultNamespace("block/water_still")),
                    new Material(Identifier.withDefaultNamespace("block/water_flow")),
                    new Material(Identifier.withDefaultNamespace("block/water_overlay")),
                    FluidTintSources.constant(0xFF000000 | fluid.tint()));
            event.register(model, fluid.source().get(), fluid.flowing().get());
        }
    }
}
