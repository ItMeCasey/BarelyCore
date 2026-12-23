package com.itmecasey.barelycore.forge.platform;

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
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** The Forge client half: queues what mods register and hands it to the events that take it. */
public final class ForgeClientPlatform implements ClientPlatform {
    private static final List<Runnable> SCREENS = new ArrayList<>();
    private static final List<Consumer<EntityRenderersEvent.RegisterRenderers>> RENDERERS = new ArrayList<>();
    private static final java.util.List<java.util.function.Consumer<net.minecraftforge.client.event.EntityRenderersEvent.RegisterLayerDefinitions>> LAYERS = new java.util.ArrayList<>();
    private static final List<KeyMapping> KEYS = new ArrayList<>();
    private static final List<Consumer<net.minecraftforge.client.event.RegisterColorHandlersEvent.Block>> BLOCK_COLORS = new ArrayList<>();
    private static final List<Consumer<net.minecraft.client.gui.LayeredDraw>> HUD_LAYERS = new ArrayList<>();

    public static void install(IEventBus modBus) {
        ForgeOverlayHooks.install(modBus);
        ForgeLooks.install(modBus);
        modBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(() -> {
            synchronized (SCREENS) {
                SCREENS.forEach(Runnable::run);
            }
            installHudLayers();
        }));
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            synchronized (RENDERERS) {
                RENDERERS.forEach(renderer -> renderer.accept(event));
            }
        });
        modBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> {
            synchronized (LAYERS) {
                LAYERS.forEach(layer -> layer.accept(event));
            }
        });
        modBus.addListener((RegisterKeyMappingsEvent event) -> {
            synchronized (KEYS) {
                KEYS.forEach(event::register);
            }
        });
        modBus.addListener((net.minecraftforge.client.event.RegisterColorHandlersEvent.Block event) -> {
            synchronized (BLOCK_COLORS) {
                BLOCK_COLORS.forEach(tint -> tint.accept(event));
            }
        });
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingIn event) ->
                Events.CLIENT_JOIN.forEach(Runnable::run));
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut event) ->
                Events.CLIENT_LEAVE.forEach(Runnable::run));
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.entity.player.ItemTooltipEvent event) -> {
            var context = net.minecraft.world.item.Item.TooltipContext.of(event.getEntity() != null ? event.getEntity().level() : null);
            for (Object raw : Events.ITEM_TOOLTIP) {
                ((com.itmecasey.barelycore.api.client.BarelyCoreClient.ItemTooltipListener) raw)
                        .append(event.getItemStack(), context, event.getFlags(), event.getToolTip());
            }
        });
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.ScreenEvent.Init.Post event) -> {
            var button = com.itmecasey.barelycore.internal.AppearanceEntry.buttonFor(event.getScreen());
            if (button != null) event.addListener(button);
        });
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent.Post event) ->
                Events.CLIENT_TICK.forEach(listener -> listener.accept(Minecraft.getInstance())));
    }

    @Override
    public <M extends AbstractContainerMenu, U extends Screen & MenuAccess<M>> void screen(Supplier<MenuType<M>> type,
            MenuScreens.ScreenConstructor<M, U> factory) {
        synchronized (SCREENS) {
            SCREENS.add(() -> MenuScreens.register(type.get(), factory));
        }
    }

    @Override
    public <T extends BlockEntity> void blockEntityRenderer(Supplier<? extends BlockEntityType<T>> type,
            BlockEntityRendererProvider<T> renderer) {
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
        net.minecraftforge.fml.ModList.get().getModContainerById(modId)
                .orElseThrow(() -> new IllegalArgumentException("No loaded mod with ID " + modId))
                .registerExtensionPoint(net.minecraftforge.client.ConfigScreenHandler.ConfigScreenFactory.class,
                        () -> new net.minecraftforge.client.ConfigScreenHandler.ConfigScreenFactory((minecraft, parent) -> factory.apply(parent)));
    }

    @Override
    public String modName(String modId) {
        return net.minecraftforge.fml.ModList.get().getModContainerById(modId)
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
            HUD_LAYERS.add(draw -> draw.add((graphics, delta) -> {
                if (!Minecraft.getInstance().options.hideGui) {
                    renderer.accept(com.itmecasey.barelycore.api.client.Canvas.of(graphics), delta.getGameTimeDeltaPartialTick(true));
                }
            }));
        }
    }

    private static void installHudLayers() {
        List<Consumer<net.minecraft.client.gui.LayeredDraw>> layers;
        synchronized (HUD_LAYERS) {
            if (HUD_LAYERS.isEmpty()) return;
            layers = List.copyOf(HUD_LAYERS);
        }
        try {
            // Forge 1.21.1 (52.1.0) removed RegisterGuiOverlaysEvent and has no AddGuiOverlayLayersEvent yet;
            // look up Gui's single LayeredDraw field by type so it stays mapping-safe.
            var gui = Minecraft.getInstance().gui;
            for (var field : net.minecraft.client.gui.Gui.class.getDeclaredFields()) {
                if (field.getType() == net.minecraft.client.gui.LayeredDraw.class) {
                    field.setAccessible(true);
                    var draw = (net.minecraft.client.gui.LayeredDraw) field.get(gui);
                    layers.forEach(layer -> layer.accept(draw));
                    return;
                }
            }
            throw new IllegalStateException("No LayeredDraw field found on net.minecraft.client.gui.Gui");
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("Failed to install BarelyCore HUD layers on Forge 1.21.1", e);
        }
    }
}
