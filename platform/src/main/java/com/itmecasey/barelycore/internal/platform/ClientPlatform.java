package com.itmecasey.barelycore.internal.platform;

import java.util.ServiceLoader;
import java.util.function.Supplier;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** The client half of {@link Platform}; only ever loaded on a client. */
public interface ClientPlatform {
    static ClientPlatform get() {
        return Holder.INSTANCE;
    }

    <M extends AbstractContainerMenu, U extends Screen & MenuAccess<M>> void screen(Supplier<MenuType<M>> type,
            MenuScreens.ScreenConstructor<M, U> factory);

    <T extends BlockEntity, S extends BlockEntityRenderState> void blockEntityRenderer(
            Supplier<? extends BlockEntityType<T>> type, BlockEntityRendererProvider<T, S> renderer);

    void keyMapping(KeyMapping mapping);

    final class Holder {
        private static final ClientPlatform INSTANCE = ServiceLoader
                .load(ClientPlatform.class, ClientPlatform.class.getClassLoader()).findFirst()
                .orElseThrow(() -> new IllegalStateException("Barely Core has no client platform implementation"));

        private Holder() {}
    }
}
