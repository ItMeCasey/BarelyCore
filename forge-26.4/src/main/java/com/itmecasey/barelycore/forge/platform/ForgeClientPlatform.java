package com.itmecasey.barelycore.forge.platform;

import com.itmecasey.barelycore.internal.Events;
import com.itmecasey.barelycore.internal.platform.ClientPlatform;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.color.block.BlockTintSources;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.registries.RegisterEvent;

/** The Forge client half: queues what mods register and hands it to the events that take it. */
public final class ForgeClientPlatform implements ClientPlatform {
    private static final List<Consumer<RegisterEvent>> SCREENS = new ArrayList<>();
    private static final List<Consumer<RegisterEvent>> RENDERERS = new ArrayList<>();
    private static final List<Consumer<EntityRenderersEvent.RegisterLayerDefinitions>> LAYERS = new ArrayList<>();
    private static final List<KeyMapping> KEYS = new ArrayList<>();
    private static final List<Consumer<net.minecraftforge.client.event.RegisterColorHandlersEvent.Block>> BLOCK_TINTS = new ArrayList<>();
    private static final List<Consumer<net.minecraftforge.client.event.AddGuiOverlayLayersEvent>> HUD_LAYERS = new ArrayList<>();

    public static void install(BusGroup modBus) {
        // Screens and block entity renderers are client registry entries from 26.4.
        RegisterEvent.getBus(modBus).addListener((RegisterEvent event) -> {
            synchronized (SCREENS) {
                // Only during this registry: the menu and block entity types are not there yet in the others.
                if (event.getRegistryKey().equals(ClientRegistries.MENU_SCREEN)) SCREENS.forEach(screen -> screen.accept(event));
            }
            synchronized (RENDERERS) {
                // Only during this registry: the menu and block entity types are not there yet in the others.
                if (event.getRegistryKey().equals(ClientRegistries.BLOCK_ENTITY_RENDERER)
                        || event.getRegistryKey().equals(ClientRegistries.ENTITY_RENDERER)) RENDERERS.forEach(renderer -> renderer.accept(event));
            }
        });
        EntityRenderersEvent.RegisterLayerDefinitions.BUS.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> {
            synchronized (LAYERS) {
                LAYERS.forEach(layer -> layer.accept(event));
            }
        });
        RegisterKeyMappingsEvent.BUS.addListener((RegisterKeyMappingsEvent event) -> {
            synchronized (KEYS) {
                KEYS.forEach(event::register);
            }
        });
        net.minecraftforge.client.event.RegisterColorHandlersEvent.Block.BUS.addListener(
                (net.minecraftforge.client.event.RegisterColorHandlersEvent.Block event) -> {
            synchronized (BLOCK_TINTS) {
                BLOCK_TINTS.forEach(tint -> tint.accept(event));
            }
        });
        net.minecraftforge.client.event.AddGuiOverlayLayersEvent.BUS.addListener(
                (net.minecraftforge.client.event.AddGuiOverlayLayersEvent event) -> {
            synchronized (HUD_LAYERS) {
                HUD_LAYERS.forEach(layer -> layer.accept(event));
            }
        });
        ModelEvent.BakeFluidModels.BUS.addListener((ModelEvent.BakeFluidModels event) -> {
            for (var fluid : ForgePlatform.fluidsToDraw()) {
                var model = new FluidModel.Unbaked(
                        new Material(Identifier.withDefaultNamespace("block/water_still")),
                        new Material(Identifier.withDefaultNamespace("block/water_flow")),
                        new Material(Identifier.withDefaultNamespace("block/water_overlay")),
                        BlockTintSources.constant(0xFF000000 | fluid.tint()))
                        .bake(event.materials(), () -> "barelycore fluid");
                event.register(fluid.source().get(), model);
                event.register(fluid.flowing().get(), model);
            }
        });
        net.minecraftforge.client.event.ScreenEvent.Init.Post.BUS.addListener(
                (net.minecraftforge.client.event.ScreenEvent.Init.Post event) -> {
            var button = com.itmecasey.barelycore.internal.AppearanceEntry.buttonFor(event.getScreen());
            if (button != null) event.addListener(button);
            VanillaContainerChrome.init(event);
        });
        net.minecraftforge.client.event.ScreenEvent.MouseButtonPressed.Pre.BUS.addListener(VanillaContainerChrome::mousePressed);
        net.minecraftforge.client.event.ScreenEvent.MouseDragged.Pre.BUS.addListener(VanillaContainerChrome::mouseDragged);
        net.minecraftforge.client.event.ScreenEvent.MouseButtonReleased.Pre.BUS.addListener(VanillaContainerChrome::mouseReleased);
        TickEvent.ClientTickEvent.Post.BUS.addListener((TickEvent.ClientTickEvent.Post event) ->
                Events.CLIENT_TICK.forEach(listener -> listener.accept(Minecraft.getInstance())));
        net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingIn.BUS.addListener(
                (net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingIn event) ->
                        Events.CLIENT_JOIN.forEach(Runnable::run));
        net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut.BUS.addListener(
                (net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut event) ->
                        Events.CLIENT_LEAVE.forEach(Runnable::run));
        net.minecraftforge.event.entity.player.ItemTooltipEvent.BUS.addListener(
                (net.minecraftforge.event.entity.player.ItemTooltipEvent event) -> {
            for (Object raw : Events.ITEM_TOOLTIP) {
                ((com.itmecasey.barelycore.api.client.BarelyCoreClient.ItemTooltipListener) raw)
                        .append(event.getItemStack(), event.getContext(), event.getFlags(), event.getToolTip());
            }
        });
        net.minecraftforge.client.event.RegisterClientTooltipComponentFactoriesEvent.BUS.addListener(
                (net.minecraftforge.client.event.RegisterClientTooltipComponentFactoriesEvent event) -> {
            event.register(com.itmecasey.barelycore.internal.tooltip.IconTitleComponent.class, c -> c);
            event.register(com.itmecasey.barelycore.internal.tooltip.DividerComponent.class, c -> c);
        });
        net.minecraftforge.client.event.RenderTooltipEvent.GatherComponents.BUS.addListener(
                net.minecraftforge.eventbus.api.priority.EventPriority.LOWEST,
                (net.minecraftforge.client.event.RenderTooltipEvent.GatherComponents event) ->
                        gatherTooltipComponents(event));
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

    private static void gatherTooltipComponents(
            net.minecraftforge.client.event.RenderTooltipEvent.GatherComponents event) {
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

    @Override
    public void configScreen(String modId, java.util.function.Function<Screen, Screen> factory) {
        net.minecraftforge.fml.ModList.getModContainerById(modId)
                .orElseThrow(() -> new IllegalArgumentException("No loaded mod with ID " + modId))
                .registerExtensionPoint(net.minecraftforge.client.ConfigScreenHandler.ConfigScreenFactory.class,
                        () -> new net.minecraftforge.client.ConfigScreenHandler.ConfigScreenFactory((minecraft, parent) -> factory.apply(parent)));
    }

    @Override
    public String modName(String modId) {
        return net.minecraftforge.fml.ModList.getModContainerById(modId)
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
    public void hudLayer(Identifier id,
            java.util.function.BiConsumer<com.itmecasey.barelycore.api.client.Canvas, Float> renderer) {
        synchronized (HUD_LAYERS) {
            HUD_LAYERS.add(event -> event.getLayeredDraw().add(id, (graphics, delta) ->
                    renderer.accept(com.itmecasey.barelycore.api.client.Canvas.of(graphics), delta.getGameTimeDeltaPartialTick(true))));
        }
    }
}
