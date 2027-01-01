package com.itmecasey.barelycore.neoforge;

import com.itmecasey.barelycore.internal.SelfTest;
import net.neoforged.fml.common.Mod;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import com.itmecasey.barelycore.selftest.ApiSelfTest;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import org.slf4j.LoggerFactory;

/** Registers Barely Core recipes and starts optional development tools. */
@Mod("barelycore")
public final class BarelyCore {
    public BarelyCore(IEventBus modBus) {
        var recipes = DeferredRegister.create(Registries.RECIPE_SERIALIZER, "barelycore");
        recipes.register("shaped_sided", () -> com.itmecasey.barelycore.internal.recipe.SidedShapedRecipe.SERIALIZER);
        recipes.register(modBus);
        com.itmecasey.barelycore.internal.HeldComponents.register();
        com.itmecasey.barelycore.api.placement.PlacementRotationPayload.register();
        com.itmecasey.barelycore.neoforge.platform.NeoForgeEvents.install(modBus);
        modBus.addListener(com.itmecasey.barelycore.neoforge.platform.NeoForgePlatform::registerPayloads);
        modBus.addListener(com.itmecasey.barelycore.neoforge.platform.NeoForgePlatform::registerCapabilities);
        com.itmecasey.barelycore.neoforge.platform.NeoForgePlatform.registerEntities(modBus);
        modBus.addListener((net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent event) ->
                event.enqueueWork(com.itmecasey.barelycore.neoforge.platform.Flammables::apply));
        com.itmecasey.barelycore.neoforge.platform.NeoForgeEntityEvents.install();
        if (net.neoforged.fml.loading.FMLEnvironment.getDist() == net.neoforged.api.distmarker.Dist.CLIENT) {
            com.itmecasey.barelycore.api.client.placement.PlacementPreviews.installClient();
            com.itmecasey.barelycore.neoforge.client.NeoForgeConfigCommand.install();
        }
        if (Boolean.getBoolean("barelycore.selftest")) {
            var apiTests = new ApiSelfTest(new NeoForgeSelfTestHooks());
            com.itmecasey.barelycore.selftest.EntitySelfTest.register();
            NeoForge.EVENT_BUS.addListener((ServerStartedEvent event) -> {
                NeoForgeTransferSelfTest.run();
                com.itmecasey.barelycore.selftest.EntitySelfTest.run(event.getServer().overworld());
                apiTests.run(event.getServer().overworld());
                SelfTest.run(event.getServer());
            });
        }
        if (Boolean.getBoolean("barelycore.dev")) {
            try {
                Class.forName("com.itmecasey.barelycore.neoforge.dev.DevHooks").getMethod("install").invoke(null);
            } catch (ReflectiveOperationException e) {
                LoggerFactory.getLogger("barelycore").warn("This build has no development tools", e);
            }
        }
    }
}
