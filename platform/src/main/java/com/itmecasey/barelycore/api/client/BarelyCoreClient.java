package com.itmecasey.barelycore.api.client;

import com.itmecasey.barelycore.api.menu.BarelyCoreMenu;
import com.itmecasey.barelycore.internal.Events;
import com.itmecasey.barelycore.internal.platform.ClientPlatform;
import java.util.Objects;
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

/**
 * Client registration. Client-only code: call it from the mod's client entry point while the mod is being constructed,
 * and never from code a dedicated server loads.
 */
public final class BarelyCoreClient {
    private BarelyCoreClient() {}

    public static <M extends AbstractContainerMenu, U extends Screen & MenuAccess<M>> void screen(
            Supplier<MenuType<M>> type, MenuScreens.ScreenConstructor<M, U> factory) {
        ClientPlatform.get().screen(Objects.requireNonNull(type, "type"), Objects.requireNonNull(factory, "factory"));
    }

    public static <M extends AbstractContainerMenu, D, U extends Screen & MenuAccess<M>> void screen(
            BarelyCoreMenu<M, D> menu, MenuScreens.ScreenConstructor<M, U> factory) {
        Objects.requireNonNull(menu, "menu");
        screen(menu::type, factory);
    }

    public static <T extends BlockEntity, S extends BlockEntityRenderState> void blockEntityRenderer(
            Supplier<? extends BlockEntityType<T>> type, BlockEntityRendererProvider<T, S> renderer) {
        ClientPlatform.get().blockEntityRenderer(Objects.requireNonNull(type, "type"),
                Objects.requireNonNull(renderer, "renderer"));
    }

    /** Registers a key binding and runs {@code onPress} once for each press. */
    public static void keyMapping(KeyMapping mapping, Consumer<Minecraft> onPress) {
        Objects.requireNonNull(mapping, "mapping");
        Objects.requireNonNull(onPress, "onPress");
        ClientPlatform.get().keyMapping(mapping);
        tick(client -> {
            while (mapping.consumeClick()) onPress.accept(client);
        });
    }

    /** Runs at the end of every client tick. */
    public static void tick(Consumer<Minecraft> listener) {
        Objects.requireNonNull(listener, "listener");
        Events.CLIENT_TICK.add(client -> listener.accept((Minecraft) client));
    }
}
