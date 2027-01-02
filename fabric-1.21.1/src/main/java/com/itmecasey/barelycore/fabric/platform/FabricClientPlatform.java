package com.itmecasey.barelycore.fabric.platform;

import com.itmecasey.barelycore.internal.Events;
import com.itmecasey.barelycore.internal.platform.ClientPlatform;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.KeyMapping;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandlerRegistry;
import net.fabricmc.fabric.api.client.render.fluid.v1.SimpleFluidRenderHandler;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** The Fabric client half; registers as soon as a mod asks. */
public final class FabricClientPlatform implements ClientPlatform {
    public static void install() {
        FabricOverlayHooks.install();
        ClientTickEvents.END_CLIENT_TICK.register(client ->
                Events.CLIENT_TICK.forEach(listener -> listener.accept(client)));
        FabricClientNetworking.receive(FabricConfigs.Sync.TYPE, (payload, player) -> FabricConfigs.apply(payload));
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> Events.CLIENT_JOIN.forEach(Runnable::run));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            FabricConfigs.restore();
            Events.CLIENT_LEAVE.forEach(Runnable::run);
        });
        net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> {
            for (Object raw : Events.ITEM_TOOLTIP) {
                ((com.itmecasey.barelycore.api.client.BarelyCoreClient.ItemTooltipListener) raw)
                        .append(stack, context, flag, lines);
            }
        });
        net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            var button = com.itmecasey.barelycore.internal.AppearanceEntry.buttonFor(screen);
            if (button != null) net.fabricmc.fabric.api.client.screen.v1.Screens.getButtons(screen).add(button);
            VanillaContainerChrome.init(screen);
        });
        net.fabricmc.fabric.api.client.rendering.v1.TooltipComponentCallback.EVENT.register(component -> {
            if (component instanceof com.itmecasey.barelycore.internal.tooltip.IconTitleComponent icon) return icon;
            if (component instanceof com.itmecasey.barelycore.internal.tooltip.DividerComponent divider) return divider;
            return null;
        });
    }

    static void fluidModel(Fluid source, Fluid flowing, int tint) {
        FluidRenderHandlerRegistry.INSTANCE.register(source, flowing, new SimpleFluidRenderHandler(
                ResourceLocation.withDefaultNamespace("block/water_still"),
                ResourceLocation.withDefaultNamespace("block/water_flow"),
                ResourceLocation.withDefaultNamespace("block/water_overlay"), 0xFF000000 | tint));
    }

    @Override
    public <M extends AbstractContainerMenu, U extends Screen & MenuAccess<M>> void screen(Supplier<MenuType<M>> type,
            MenuScreens.ScreenConstructor<M, U> factory) {
        MenuScreens.register(type.get(), factory);
    }

    @Override
    public <T extends BlockEntity> void blockEntityRenderer(Supplier<? extends BlockEntityType<T>> type,
            BlockEntityRendererProvider<T> renderer) {
        BlockEntityRenderers.register(type.get(), renderer);
    }

    @Override
    public <T extends net.minecraft.world.entity.Entity> void entityRenderer(
            java.util.function.Supplier<? extends net.minecraft.world.entity.EntityType<? extends T>> type,
            net.minecraft.client.renderer.entity.EntityRendererProvider<T> renderer) {
        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(type.get(), renderer);
    }

    @Override
    public void modelLayer(net.minecraft.client.model.geom.ModelLayerLocation location,
            java.util.function.Supplier<net.minecraft.client.model.geom.builders.LayerDefinition> definition) {
        net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry.registerModelLayer(location, definition::get);
    }

    @Override
    public void configScreen(String modId, java.util.function.Function<Screen, Screen> factory) {
        com.itmecasey.barelycore.internal.ConfigScreens.add(modId, factory);
    }

    @Override
    public String modName(String modId) {
        return net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer(modId)
                .map(container -> container.getMetadata().getName()).orElse(modId);
    }

    @Override
    public void keyMapping(KeyMapping mapping) {
        KeyBindingHelper.registerKeyBinding(mapping);
    }

    @Override
    public void blockColor(net.minecraft.client.color.block.BlockColor color,
            java.util.List<Supplier<? extends net.minecraft.world.level.block.Block>> blocks) {
        net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry.BLOCK.register(color,
                blocks.stream().map(Supplier::get).toArray(net.minecraft.world.level.block.Block[]::new));
    }

    @Override
    public void hudLayer(ResourceLocation id,
            java.util.function.BiConsumer<com.itmecasey.barelycore.api.client.Canvas, Float> renderer) {
        net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback.EVENT.register((graphics, delta) ->
                renderer.accept(com.itmecasey.barelycore.api.client.Canvas.of(graphics), delta.getGameTimeDeltaPartialTick(true)));
    }
}
