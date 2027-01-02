package com.itmecasey.barelycore.neoforge.platform;

import com.itmecasey.barelycore.internal.Events;
import com.itmecasey.barelycore.internal.platform.ClientPlatform;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/** The NeoForge client half: queues what mods register and hands it to the events that take it. */
@EventBusSubscriber(modid = "barelycore", value = Dist.CLIENT)
public final class NeoForgeClientPlatform implements ClientPlatform {
    private static final List<Consumer<RegisterMenuScreensEvent>> SCREENS = new ArrayList<>();
    private static final List<Consumer<EntityRenderersEvent.RegisterRenderers>> RENDERERS = new ArrayList<>();
    private static final List<Consumer<EntityRenderersEvent.RegisterLayerDefinitions>> LAYERS = new ArrayList<>();
    private static final List<KeyMapping> KEYS = new ArrayList<>();
    private static final List<Consumer<net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.BlockTintSources>> BLOCK_TINTS = new ArrayList<>();
    private static final List<Consumer<net.neoforged.neoforge.client.event.RegisterGuiLayersEvent>> HUD_LAYERS = new ArrayList<>();

    @Override
    public <M extends AbstractContainerMenu, U extends Screen & MenuAccess<M>> void screen(Supplier<MenuType<M>> type,
            MenuScreens.ScreenConstructor<M, U> factory) {
        synchronized (SCREENS) {
            SCREENS.add(event -> event.register(type.get(), factory));
        }
    }

    @Override
    public <T extends BlockEntity, S extends BlockEntityRenderState> void blockEntityRenderer(
            Supplier<? extends BlockEntityType<T>> type, BlockEntityRendererProvider<T, S> renderer) {
        synchronized (RENDERERS) {
            RENDERERS.add(event -> event.registerBlockEntityRenderer(type.get(), renderer));
        }
    }

    @Override
    public <T extends net.minecraft.world.entity.Entity> void entityRenderer(
            Supplier<? extends net.minecraft.world.entity.EntityType<? extends T>> type,
            net.minecraft.client.renderer.entity.EntityRendererProvider<T> renderer) {
        synchronized (RENDERERS) {
            RENDERERS.add(event -> event.registerEntityRenderer(type.get(), renderer));
        }
    }

    @Override
    public void modelLayer(net.minecraft.client.model.geom.ModelLayerLocation location,
            Supplier<net.minecraft.client.model.geom.builders.LayerDefinition> definition) {
        synchronized (LAYERS) {
            LAYERS.add(event -> event.registerLayerDefinition(location, definition));
        }
    }

    @SubscribeEvent
    public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        synchronized (LAYERS) {
            LAYERS.forEach(layer -> layer.accept(event));
        }
    }

    @Override
    public void configScreen(String modId, java.util.function.Function<Screen, Screen> factory) {
        net.neoforged.fml.ModList.get().getModContainerById(modId)
                .orElseThrow(() -> new IllegalArgumentException("No loaded mod with ID " + modId))
                .registerExtensionPoint(net.neoforged.neoforge.client.gui.IConfigScreenFactory.class,
                        (container, parent) -> factory.apply(parent));
    }

    @Override
    public String modName(String modId) {
        return net.neoforged.fml.ModList.get().getModContainerById(modId)
                .map(container -> container.getModInfo().getDisplayName()).orElse(modId);
    }

    @Override
    public void keyMapping(KeyMapping mapping) {
        synchronized (KEYS) {
            KEYS.add(mapping);
        }
    }

    @Override
    public void blockTint(List<net.minecraft.client.color.block.BlockTintSource> tints,
            List<Supplier<? extends net.minecraft.world.level.block.Block>> blocks) {
        synchronized (BLOCK_TINTS) {
            BLOCK_TINTS.add(event -> event.register(tints,
                    blocks.stream().map(Supplier::get).toArray(net.minecraft.world.level.block.Block[]::new)));
        }
    }

    @Override
    public void hudLayer(net.minecraft.resources.Identifier id,
            java.util.function.BiConsumer<com.itmecasey.barelycore.api.client.Canvas, Float> renderer) {
        synchronized (HUD_LAYERS) {
            HUD_LAYERS.add(event -> event.registerAboveAll(id, (graphics, delta) ->
                    renderer.accept(com.itmecasey.barelycore.api.client.Canvas.of(graphics), delta.getGameTimeDeltaPartialTick(true))));
        }
    }

    @SubscribeEvent
    public static void blockTints(net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.BlockTintSources event) {
        synchronized (BLOCK_TINTS) {
            BLOCK_TINTS.forEach(tint -> tint.accept(event));
        }
    }

    @SubscribeEvent
    public static void hudLayers(net.neoforged.neoforge.client.event.RegisterGuiLayersEvent event) {
        synchronized (HUD_LAYERS) {
            HUD_LAYERS.forEach(layer -> layer.accept(event));
        }
    }

    @SubscribeEvent
    public static void screens(RegisterMenuScreensEvent event) {
        synchronized (SCREENS) {
            SCREENS.forEach(screen -> screen.accept(event));
        }
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        synchronized (RENDERERS) {
            RENDERERS.forEach(renderer -> renderer.accept(event));
        }
    }

    @SubscribeEvent
    public static void keys(RegisterKeyMappingsEvent event) {
        synchronized (KEYS) {
            KEYS.forEach(event::register);
        }
    }

    @SubscribeEvent
    public static void options(net.neoforged.neoforge.client.event.ScreenEvent.Init.Post event) {
        var button = com.itmecasey.barelycore.internal.AppearanceEntry.buttonFor(event.getScreen());
        if (button != null) event.addListener(button);
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        Events.CLIENT_TICK.forEach(listener -> listener.accept(Minecraft.getInstance()));
    }

    @SubscribeEvent
    public static void loggingIn(net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingIn event) {
        Events.CLIENT_JOIN.forEach(Runnable::run);
    }

    @SubscribeEvent
    public static void loggingOut(net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut event) {
        Events.CLIENT_LEAVE.forEach(Runnable::run);
    }

    @SubscribeEvent
    public static void itemTooltip(net.neoforged.neoforge.event.entity.player.ItemTooltipEvent event) {
        for (Object raw : Events.ITEM_TOOLTIP) {
            ((com.itmecasey.barelycore.api.client.BarelyCoreClient.ItemTooltipListener) raw)
                    .append(event.getItemStack(), event.getContext(), event.getFlags(), event.getToolTip());
        }
    }

    private static boolean shouldStyleTooltipFrame() {
        var look = com.itmecasey.barelycore.internal.AppearanceStore.get();
        return com.itmecasey.barelycore.internal.tooltip.TooltipStyle.shouldStyleFrame(
                look.restyleVanilla(), look.vanilla(), com.itmecasey.barelycore.api.compat.BarelyCoreMods::isLoaded);
    }

    private static Integer rarityRgb(net.minecraft.world.item.ItemStack stack) {
        if (stack.isEmpty() || stack.getRarity() == net.minecraft.world.item.Rarity.COMMON) {
            return null;
        }
        var color = stack.getRarity().getStyleModifier().apply(net.minecraft.network.chat.Style.EMPTY).getColor();
        return color == null ? null : color.getValue();
    }

    @SubscribeEvent
    public static void tooltipComponentFactories(
            net.neoforged.neoforge.client.event.RegisterClientTooltipComponentFactoriesEvent event) {
        event.register(com.itmecasey.barelycore.internal.tooltip.IconTitleComponent.class, c -> c);
        event.register(com.itmecasey.barelycore.internal.tooltip.DividerComponent.class, c -> c);
    }

    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST)
    public static void gatherTooltipComponents(
            net.neoforged.neoforge.client.event.RenderTooltipEvent.GatherComponents event) {
        if (!shouldStyleTooltipFrame()) {
            return;
        }
        var stack = event.getItemStack();
        var elements = event.getTooltipElements();
        if (stack.isEmpty() || elements.isEmpty()) {
            return;
        }
        var first = elements.get(0).left();
        if (first.isEmpty()) {
            return;
        }
        net.minecraft.network.chat.Component title = first.get() instanceof net.minecraft.network.chat.Component component
                ? component
                : stack.getStyledHoverName();
        elements.set(0, com.mojang.datafixers.util.Either.right(
                new com.itmecasey.barelycore.internal.tooltip.IconTitleComponent(stack, title)));
        // Drop vanilla's blank spacer line right under the item name so there is no gap above the divider.
        while (elements.size() > 1 && elements.get(1).left()
                .map(text -> text.getString().isEmpty()).orElse(false)) {
            elements.remove(1);
        }
        if (elements.size() > 1) {
            int border = com.itmecasey.barelycore.internal.tooltip.TooltipStyle.borderColor(
                    com.itmecasey.barelycore.api.client.Themes.current()
                            .color(com.itmecasey.barelycore.api.theme.Theme.Color.BORDER),
                    rarityRgb(stack));
            elements.add(1, com.mojang.datafixers.util.Either.right(
                    new com.itmecasey.barelycore.internal.tooltip.DividerComponent(
                            com.itmecasey.barelycore.internal.tooltip.TooltipStyle.dividerColor(border))));
        }
    }
}
