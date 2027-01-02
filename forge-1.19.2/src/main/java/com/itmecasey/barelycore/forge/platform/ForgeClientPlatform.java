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

    public static void install(IEventBus modBus) {
        ForgeOverlayHooks.install(modBus);
        modBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(() -> {
            synchronized (SCREENS) {
                SCREENS.forEach(Runnable::run);
            }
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
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.ScreenEvent.Init.Post event) -> {
            var button = com.itmecasey.barelycore.internal.AppearanceEntry.buttonFor(event.getScreen());
            if (button != null) event.addListener(button);
            VanillaContainerChrome.init(event);
        });
        MinecraftForge.EVENT_BUS.addListener(VanillaContainerChrome::mousePressed);
        MinecraftForge.EVENT_BUS.addListener(VanillaContainerChrome::mouseDragged);
        MinecraftForge.EVENT_BUS.addListener(VanillaContainerChrome::mouseReleased);
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent event) -> {
            if (event.phase == TickEvent.Phase.END) Events.CLIENT_TICK.forEach(listener -> listener.accept(Minecraft.getInstance()));
        });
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
}
