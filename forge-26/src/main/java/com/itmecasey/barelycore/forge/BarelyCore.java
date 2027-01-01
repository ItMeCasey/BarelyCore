package com.itmecasey.barelycore.forge;

import com.itmecasey.barelycore.forge.platform.ForgeClientPlatform;
import com.itmecasey.barelycore.forge.platform.ForgeEvents;
import com.itmecasey.barelycore.forge.platform.ForgeHeld;
import com.itmecasey.barelycore.forge.platform.ForgePlatform;
import com.itmecasey.barelycore.forge.platform.ForgeTransferSelfTest;
import com.itmecasey.barelycore.internal.HeldComponents;
import com.itmecasey.barelycore.internal.SelfTest;
import com.itmecasey.barelycore.internal.recipe.SidedShapedRecipe;
import com.itmecasey.barelycore.selftest.ApiSelfTest;
import net.minecraft.core.registries.Registries;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.registries.DeferredRegister;
import org.slf4j.LoggerFactory;

/** Registers Barely Core recipes, installs the platform's listeners and starts optional development tools. */
@Mod("barelycore")
public final class BarelyCore {
    public BarelyCore(FMLJavaModLoadingContext context) {
        var modBus = context.getModBusGroup();
        var recipes = DeferredRegister.create(Registries.RECIPE_SERIALIZER, "barelycore");
        recipes.register("shaped_sided", () -> SidedShapedRecipe.SERIALIZER);
        recipes.register(modBus);
        HeldComponents.register();
        com.itmecasey.barelycore.api.placement.PlacementRotationPayload.register();
        ForgeEvents.install(modBus);
        ForgeHeld.install();
        ForgePlatform.install();
        com.itmecasey.barelycore.forge.platform.ForgeEntityEvents.install();
        FMLCommonSetupEvent.getBus(modBus).addListener(event -> event.enqueueWork(ForgePlatform::buildChannels));
        FMLCommonSetupEvent.getBus(modBus).addListener(event -> event.enqueueWork(com.itmecasey.barelycore.forge.platform.Flammables::apply));
        if (FMLEnvironment.dist == Dist.CLIENT) {
            ForgeClientPlatform.install(modBus);
            ForgeOverlayHooks.install();
            com.itmecasey.barelycore.api.client.placement.PlacementPreviews.installClient();
            ForgeConfigCommand.install();
            ForgeConfigCommand.install();
        }
        if (Boolean.getBoolean("barelycore.selftest")) {
            var apiTests = new ApiSelfTest(new ForgeSelfTestHooks());
            com.itmecasey.barelycore.selftest.EntitySelfTest.register();
            ServerStartedEvent.BUS.addListener((ServerStartedEvent event) -> {
                com.itmecasey.barelycore.selftest.EntitySelfTest.run(event.getServer().overworld());
                ForgeTransferSelfTest.run();
                apiTests.run(event.getServer().overworld());
                SelfTest.run(event.getServer());
            });
        }
        if (Boolean.getBoolean("barelycore.dev")) {
            try {
                Class.forName("com.itmecasey.barelycore.forge.dev.DevHooks").getMethod("install").invoke(null);
            } catch (ReflectiveOperationException e) {
                LoggerFactory.getLogger("barelycore").warn("This build has no development tools", e);
            }
        }
    }
}
