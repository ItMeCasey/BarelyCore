package com.itmecasey.barelycore.neoforge.platform;

import com.itmecasey.barelycore.internal.Events;
import com.itmecasey.barelycore.internal.platform.ClientPlatform;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.core.registries.BuiltInRegistries;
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
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

/** The NeoForge client half: queues what mods register and hands it to the events that take it. */
@EventBusSubscriber(modid = "barelycore", value = Dist.CLIENT)
public final class NeoForgeClientPlatform implements ClientPlatform {
    private static final List<Consumer<RegisterEvent>> SCREENS = new ArrayList<>();
    private static final List<Consumer<RegisterEvent>> RENDERERS = new ArrayList<>();
    private static final List<Consumer<EntityRenderersEvent.RegisterLayerDefinitions>> LAYERS = new ArrayList<>();
    private static final List<KeyMapping> KEYS = new ArrayList<>();
    private static final List<Consumer<net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.BlockTintSources>> BLOCK_TINTS = new ArrayList<>();
    private static final List<Consumer<net.neoforged.neoforge.client.event.RegisterHudLayersEvent>> HUD_LAYERS = new ArrayList<>();

    @Override
    public <M extends AbstractContainerMenu, U extends Screen & MenuAccess<M>> void screen(Supplier<MenuType<M>> type,
            MenuScreens.ScreenConstructor<M, U> factory) {
        // 26.4 keeps screens in a registry that refuses one value twice, and a mod may give several menus one factory
        MenuScreens.ScreenConstructor<M, U> own = factory::create;
        synchronized (SCREENS) {
            SCREENS.add(event -> event.register(ClientRegistries.MENU_SCREEN,
                    BuiltInRegistries.MENU.getKey(type.get()), () -> own));
        }
    }

    @Override
    public <T extends BlockEntity, S extends BlockEntityRenderState> void blockEntityRenderer(
            Supplier<? extends BlockEntityType<T>> type, BlockEntityRendererProvider<T, S> renderer) {
        synchronized (RENDERERS) {
            RENDERERS.add(event -> {
                if (event.getRegistryKey().equals(ClientRegistries.BLOCK_ENTITY_RENDERER)) event.register(ClientRegistries.BLOCK_ENTITY_RENDERER,
                        BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type.get()), () -> renderer);
            });
        }
    }

    @Override
    public <T extends net.minecraft.world.entity.Entity> void entityRenderer(
            Supplier<? extends net.minecraft.world.entity.EntityType<? extends T>> type,
            net.minecraft.client.renderer.entity.EntityRendererProvider<T> renderer) {
        synchronized (RENDERERS) {
            RENDERERS.add(event -> {
                if (event.getRegistryKey().equals(ClientRegistries.ENTITY_RENDERER)) event.register(ClientRegistries.ENTITY_RENDERER,
                        BuiltInRegistries.ENTITY_TYPE.getKey(type.get()), () -> renderer);
            });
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
            HUD_LAYERS.add(event -> event.registerAboveAll(id, graphics ->
                    renderer.accept(com.itmecasey.barelycore.api.client.Canvas.of(graphics),
                            net.minecraft.client.Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true))));
        }
    }

    @SubscribeEvent
    public static void blockTints(net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.BlockTintSources event) {
        synchronized (BLOCK_TINTS) {
            BLOCK_TINTS.forEach(tint -> tint.accept(event));
        }
    }

    @SubscribeEvent
    public static void hudLayers(net.neoforged.neoforge.client.event.RegisterHudLayersEvent event) {
        synchronized (HUD_LAYERS) {
            HUD_LAYERS.forEach(layer -> layer.accept(event));
        }
    }

    /** Screens and block entity renderers are client registry entries from 26.4. */
    @SubscribeEvent
    public static void clientRegistries(RegisterEvent event) {
        synchronized (SCREENS) {
            // Only during this registry: the menu and block entity types are not there yet in the others.
                if (event.getRegistryKey().equals(ClientRegistries.MENU_SCREEN)) SCREENS.forEach(screen -> screen.accept(event));
        }
        synchronized (RENDERERS) {
            // Only during this registry: the menu and block entity types are not there yet in the others.
                if (event.getRegistryKey().equals(ClientRegistries.BLOCK_ENTITY_RENDERER)
                        || event.getRegistryKey().equals(ClientRegistries.ENTITY_RENDERER)) RENDERERS.forEach(renderer -> renderer.accept(event));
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
        VanillaContainerChrome.init(event);
    }

    @SubscribeEvent
    public static void containerMousePressed(net.neoforged.neoforge.client.event.ScreenEvent.MouseButtonPressed.Pre event) {
        VanillaContainerChrome.mousePressed(event);
    }

    @SubscribeEvent
    public static void containerMouseDragged(net.neoforged.neoforge.client.event.ScreenEvent.MouseDragged.Pre event) {
        VanillaContainerChrome.mouseDragged(event);
    }

    @SubscribeEvent
    public static void containerMouseReleased(net.neoforged.neoforge.client.event.ScreenEvent.MouseButtonReleased.Pre event) {
        VanillaContainerChrome.mouseReleased(event);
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
        var theme = com.itmecasey.barelycore.api.client.Themes.current();
        int panelColor = theme.color(com.itmecasey.barelycore.api.theme.Theme.Color.PANEL);
        int textColor = theme.color(com.itmecasey.barelycore.api.theme.Theme.Color.TEXT);
        int mutedColor = theme.color(com.itmecasey.barelycore.api.theme.Theme.Color.TEXT_MUTED);
        boolean lightPanel = com.itmecasey.barelycore.internal.tooltip.TooltipStyle.isLightColor(panelColor);
        Integer rarity = rarityRgb(stack);
        int titleColor = rarity != null ? (0xFF000000 | rarity) : textColor;
        if (lightPanel) {
            title = recolorForLight(title, panelColor, textColor, mutedColor);
            titleColor = com.itmecasey.barelycore.internal.tooltip.TooltipStyle.readableTextColor(
                    panelColor, textColor, mutedColor, rarity);
        }
        elements.set(0, com.mojang.datafixers.util.Either.right(
                new com.itmecasey.barelycore.internal.tooltip.IconTitleComponent(stack, title, titleColor, !lightPanel)));
        while (elements.size() > 1 && elements.get(1).left()
                .map(text -> text.getString(1).isEmpty()).orElse(false)) {
            elements.remove(1);
        }
        if (elements.size() > 1) {
            if (lightPanel) {
                for (int i = 1; i < elements.size(); i++) {
                    var left = elements.get(i).left();
                    if (left.isPresent() && left.get() instanceof net.minecraft.network.chat.Component line) {
                        elements.set(i, com.mojang.datafixers.util.Either.left(
                                recolorForLight(line, panelColor, textColor, mutedColor)));
                    }
                }
            }
            int border = com.itmecasey.barelycore.internal.tooltip.TooltipStyle.borderColor(
                    theme.color(com.itmecasey.barelycore.api.theme.Theme.Color.BORDER), rarity);
            elements.add(1, com.mojang.datafixers.util.Either.right(
                    new com.itmecasey.barelycore.internal.tooltip.DividerComponent(
                            com.itmecasey.barelycore.internal.tooltip.TooltipStyle.dividerColor(border))));
        }
    }

    private static net.minecraft.network.chat.Component recolorForLight(
            net.minecraft.network.chat.Component component, int panelColor, int textColor, int mutedColor) {
        var style = component.getStyle();
        Integer srcRgb = style.getColor() == null ? null : style.getColor().getValue();
        int fixed = com.itmecasey.barelycore.internal.tooltip.TooltipStyle.readableTextColor(
                panelColor, textColor, mutedColor, srcRgb);
        var copy = component.plainCopy().setStyle(style.withColor(fixed & 0xFFFFFF).withShadowColor(0));
        for (var sibling : component.getSiblings()) {
            copy.append(recolorForLight(sibling, panelColor, textColor, mutedColor));
        }
        return copy;
    }
}
