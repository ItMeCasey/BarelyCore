package com.itmecasey.barelycore.fabric;

import com.itmecasey.barelycore.fabric.platform.FabricEvents;
import com.itmecasey.barelycore.fabric.platform.FabricSelfTestHooks;
import com.itmecasey.barelycore.internal.HeldComponents;
import com.itmecasey.barelycore.internal.SelfTest;
import com.itmecasey.barelycore.internal.recipe.SidedShapedRecipe;
import com.itmecasey.barelycore.selftest.ApiSelfTest;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;

/** Entry point for Barely Core: its recipe serializer, item components and event forwarding. */
public final class BarelyCore implements ModInitializer {
    @Override
    public void onInitialize() {
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER,
                Identifier.fromNamespaceAndPath("barelycore", "shaped_sided"), SidedShapedRecipe.SERIALIZER);
        HeldComponents.register();
        com.itmecasey.barelycore.api.placement.PlacementRotationPayload.register();
        FabricEvents.install();
        com.itmecasey.barelycore.fabric.platform.FabricEntityEvents.install();
        if (Boolean.getBoolean("barelycore.selftest")) {
            var tests = new ApiSelfTest(new FabricSelfTestHooks());
            com.itmecasey.barelycore.selftest.EntitySelfTest.register();
            // Fabric reports an entity once its chunk tracks entities, which takes a few ticks after the start.
            ServerLifecycleEvents.SERVER_STARTED.register(server -> {
                var at = server.overworld().getRespawnData().pos();
                server.overworld().setChunkForced(at.getX() >> 4, at.getZ() >> 4, true);
            });
            int[] ticks = {0};
            ServerTickEvents.END_SERVER_TICK.register(server -> {
                if (++ticks[0] != 100) return;
                com.itmecasey.barelycore.selftest.EntitySelfTest.run(server.overworld());
                tests.run(server.overworld());
                SelfTest.run(server);
            });
        }
    }
}
