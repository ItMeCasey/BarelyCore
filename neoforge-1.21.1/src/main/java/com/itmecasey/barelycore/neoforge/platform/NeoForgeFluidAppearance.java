package com.itmecasey.barelycore.neoforge.platform;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/** Gives every BarelyCore fluid the vanilla water textures in its tint. */
@SuppressWarnings("removal") // newer NeoForge picks the bus itself; the older 21.1 versions this build allows need it named
@EventBusSubscriber(modid = "barelycore", value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class NeoForgeFluidAppearance {
    private NeoForgeFluidAppearance() {}

    @SubscribeEvent
    public static void register(RegisterClientExtensionsEvent event) {
        for (var fluid : NeoForgePlatform.fluidsToDraw()) {
            event.registerFluidType(new IClientFluidTypeExtensions() {
                @Override
                public ResourceLocation getStillTexture() {
                    return ResourceLocation.withDefaultNamespace("block/water_still");
                }

                @Override
                public ResourceLocation getFlowingTexture() {
                    return ResourceLocation.withDefaultNamespace("block/water_flow");
                }

                @Override
                public ResourceLocation getOverlayTexture() {
                    return ResourceLocation.withDefaultNamespace("block/water_overlay");
                }

                @Override
                public int getTintColor() {
                    return 0xFF000000 | fluid.tint();
                }
            }, fluid.source().get().getFluidType());
        }
    }
}
