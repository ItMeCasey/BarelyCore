package com.itmecasey.barelycore.fabric.platform;

import com.itmecasey.barelycore.api.fluid.BarelyCoreFluid;
import com.itmecasey.barelycore.internal.Events;
import com.itmecasey.barelycore.internal.platform.ClientPlatform;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderingRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.color.block.BlockTintSources;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** The Fabric client half; registers as soon as a mod asks. */
public final class FabricClientPlatform implements ClientPlatform {
    public static void install() {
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
            if (button != null) net.fabricmc.fabric.api.client.screen.v1.Screens.getWidgets(screen).add(button);
            VanillaContainerChrome.init(screen);
        });
        net.fabricmc.fabric.api.client.rendering.v1.ClientTooltipComponentCallback.EVENT.register(component -> {
            if (component instanceof com.itmecasey.barelycore.internal.tooltip.IconTitleComponent icon) {
                return icon;
            }
            if (component instanceof com.itmecasey.barelycore.internal.tooltip.DividerComponent divider) {
                return divider;
            }
            return null;
        });
    }

    static void fluidModel(BarelyCoreFluid fluid, int tint) {
        FluidRenderingRegistry.register(fluid.source().get(), new FluidModel.Unbaked(
                new Material(Identifier.withDefaultNamespace("block/water_still")),
                new Material(Identifier.withDefaultNamespace("block/water_flow")),
                new Material(Identifier.withDefaultNamespace("block/water_overlay")),
                BlockTintSources.constant(0xFF000000 | tint)));
    }

    @Override
    public <M extends AbstractContainerMenu, U extends Screen & MenuAccess<M>> void screen(Supplier<MenuType<M>> type,
            MenuScreens.ScreenConstructor<M, U> factory) {
        // 26.4 keeps screens in a registry that refuses one value twice, and a mod may give several menus one factory
        MenuScreens.ScreenConstructor<M, U> own = factory::create;
        Registry.register(BuiltInClientRegistries.MENU_SCREEN, BuiltInRegistries.MENU.getKey(type.get()), own);
    }

    @Override
    public <T extends BlockEntity, S extends BlockEntityRenderState> void blockEntityRenderer(
            Supplier<? extends BlockEntityType<T>> type, BlockEntityRendererProvider<T, S> renderer) {
        Registry.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER,
                BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type.get()), renderer);
    }

    @Override
    public <T extends net.minecraft.world.entity.Entity> void entityRenderer(
            Supplier<? extends net.minecraft.world.entity.EntityType<? extends T>> type,
            net.minecraft.client.renderer.entity.EntityRendererProvider<T> renderer) {
        Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(type.get()), renderer);
    }

    @Override
    public void modelLayer(net.minecraft.client.model.geom.ModelLayerLocation location,
            Supplier<net.minecraft.client.model.geom.builders.LayerDefinition> definition) {
        net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(location, definition::get);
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
        KeyMappingHelper.registerKeyMapping(mapping);
    }

    @Override
    public void blockTint(java.util.List<net.minecraft.client.color.block.BlockTintSource> tints,
            java.util.List<Supplier<? extends net.minecraft.world.level.block.Block>> blocks) {
        net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry.register(tints,
                blocks.stream().map(Supplier::get).toArray(net.minecraft.world.level.block.Block[]::new));
    }

    @Override
    public void hudLayer(Identifier id,
            java.util.function.BiConsumer<com.itmecasey.barelycore.api.client.Canvas, Float> renderer) {
        net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.addLast(id, graphics ->
                renderer.accept(com.itmecasey.barelycore.api.client.Canvas.of(graphics),
                        net.minecraft.client.Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true)));
    }
}
