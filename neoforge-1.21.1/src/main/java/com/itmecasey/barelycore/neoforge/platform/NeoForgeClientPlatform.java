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
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/** The NeoForge client half: queues what mods register and hands it to the events that take it. */
@SuppressWarnings("removal") // newer NeoForge picks the bus itself; the older 21.1 versions this build allows need it named
@EventBusSubscriber(modid = "barelycore", value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class NeoForgeClientPlatform implements ClientPlatform {
    private static final List<Consumer<RegisterMenuScreensEvent>> SCREENS = new ArrayList<>();
    private static final List<Consumer<EntityRenderersEvent.RegisterRenderers>> RENDERERS = new ArrayList<>();
    private static final java.util.List<java.util.function.Consumer<net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterLayerDefinitions>> LAYERS = new java.util.ArrayList<>();
    private static final List<KeyMapping> KEYS = new ArrayList<>();
    private static final List<Consumer<net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Block>> BLOCK_COLORS = new ArrayList<>();
    private static final List<Consumer<net.neoforged.neoforge.client.event.RegisterGuiLayersEvent>> HUD_LAYERS = new ArrayList<>();

    @Override
    public <M extends AbstractContainerMenu, U extends Screen & MenuAccess<M>> void screen(Supplier<MenuType<M>> type,
            MenuScreens.ScreenConstructor<M, U> factory) {
        synchronized (SCREENS) {
            SCREENS.add(event -> event.register(type.get(), factory));
        }
    }

    @Override
    public <T extends BlockEntity> void blockEntityRenderer(
            Supplier<? extends BlockEntityType<T>> type, BlockEntityRendererProvider<T> renderer) {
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
    public void blockColor(net.minecraft.client.color.block.BlockColor color,
            List<Supplier<? extends net.minecraft.world.level.block.Block>> blocks) {
        synchronized (BLOCK_COLORS) {
            BLOCK_COLORS.add(event -> event.register(color,
                    blocks.stream().map(Supplier::get).toArray(net.minecraft.world.level.block.Block[]::new)));
        }
    }

    @Override
    public void hudLayer(net.minecraft.resources.ResourceLocation id,
            java.util.function.BiConsumer<com.itmecasey.barelycore.api.client.Canvas, Float> renderer) {
        synchronized (HUD_LAYERS) {
            HUD_LAYERS.add(event -> event.registerAboveAll(id, (graphics, delta) ->
                    renderer.accept(com.itmecasey.barelycore.api.client.Canvas.of(graphics), delta.getGameTimeDeltaPartialTick(true))));
        }
    }

    @SubscribeEvent
    public static void blockColors(net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Block event) {
        synchronized (BLOCK_COLORS) {
            BLOCK_COLORS.forEach(tint -> tint.accept(event));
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
    public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        synchronized (LAYERS) {
            LAYERS.forEach(layer -> layer.accept(event));
        }
    }

    @SubscribeEvent
    public static void keys(RegisterKeyMappingsEvent event) {
        synchronized (KEYS) {
            KEYS.forEach(event::register);
        }
    }

    @SubscribeEvent
    public static void tooltipComponentFactories(
            net.neoforged.neoforge.client.event.RegisterClientTooltipComponentFactoriesEvent event) {
        event.register(com.itmecasey.barelycore.internal.tooltip.IconTitleComponent.class, c -> c);
        event.register(com.itmecasey.barelycore.internal.tooltip.DividerComponent.class, c -> c);
    }

    @EventBusSubscriber(modid = "barelycore", value = Dist.CLIENT)
    public static final class GameEvents {
        @SubscribeEvent
        public static void loggingIn(net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingIn event) {
            Events.CLIENT_JOIN.forEach(Runnable::run);
        }

        @SubscribeEvent
        public static void loggingOut(net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut event) {
            Events.CLIENT_LEAVE.forEach(Runnable::run);
        }

        @SubscribeEvent
        public static void screenInit(net.neoforged.neoforge.client.event.ScreenEvent.Init.Post event) {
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
                    : stack.getHoverName();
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
                    .map(text -> text.getString().isEmpty()).orElse(false)) {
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
                int maxWidth = 0;
                var font = Minecraft.getInstance().font;
                for (var el : elements) {
                    if (el.left().isPresent()) {
                        maxWidth = Math.max(maxWidth, font.width(el.left().get()));
                    } else if (el.right().isPresent() && el.right().get() instanceof com.itmecasey.barelycore.internal.tooltip.IconTitleComponent ic) {
                        maxWidth = Math.max(maxWidth, ic.getWidth(font));
                    }
                }
                elements.add(1, com.mojang.datafixers.util.Either.right(
                        new com.itmecasey.barelycore.internal.tooltip.DividerComponent(
                                com.itmecasey.barelycore.internal.tooltip.TooltipStyle.dividerColor(border), maxWidth)));
            }
        }

        @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST)
        public static void tooltipColor(net.neoforged.neoforge.client.event.RenderTooltipEvent.Color event) {
            if (!shouldStyleTooltipFrame()) {
                return;
            }
            var theme = com.itmecasey.barelycore.api.client.Themes.current();
            var look = com.itmecasey.barelycore.internal.AppearanceStore.get();
            int bgStart = com.itmecasey.barelycore.internal.tooltip.TooltipStyle.backgroundColor(
                    theme.color(com.itmecasey.barelycore.api.theme.Theme.Color.PANEL), look.opacity());
            int bgEnd = com.itmecasey.barelycore.internal.tooltip.TooltipStyle.backgroundEndColor(bgStart);
            int borderStart = com.itmecasey.barelycore.internal.tooltip.TooltipStyle.borderColor(
                    theme.color(com.itmecasey.barelycore.api.theme.Theme.Color.BORDER), rarityRgb(event.getItemStack()));
            int borderEnd = com.itmecasey.barelycore.internal.tooltip.TooltipStyle.borderEndColor(borderStart);
            event.setBackgroundStart(bgStart);
            event.setBackgroundEnd(bgEnd);
            event.setBorderStart(borderStart);
            event.setBorderEnd(borderEnd);
        }

        private static net.minecraft.network.chat.Component recolorForLight(
                net.minecraft.network.chat.Component component, int panelColor, int textColor, int mutedColor) {
            var style = component.getStyle();
            Integer srcRgb = style.getColor() == null ? null : style.getColor().getValue();
            int fixed = com.itmecasey.barelycore.internal.tooltip.TooltipStyle.readableTextColor(
                    panelColor, textColor, mutedColor, srcRgb);
            var copy = component.plainCopy().setStyle(style.withColor(fixed & 0xFFFFFF));
            for (var sibling : component.getSiblings()) {
                copy.append(recolorForLight(sibling, panelColor, textColor, mutedColor));
            }
            return copy;
        }
    }
}
