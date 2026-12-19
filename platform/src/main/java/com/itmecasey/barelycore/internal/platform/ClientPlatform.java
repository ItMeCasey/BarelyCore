package com.itmecasey.barelycore.internal.platform;

import java.util.List;
import java.util.ServiceLoader;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import com.itmecasey.barelycore.api.client.Canvas;

/** The client half of {@link Platform}; only ever loaded on a client. */
public interface ClientPlatform {
    static ClientPlatform get() {
        return Holder.INSTANCE;
    }

    <M extends AbstractContainerMenu, U extends Screen & MenuAccess<M>> void screen(Supplier<MenuType<M>> type,
            MenuScreens.ScreenConstructor<M, U> factory);

    <T extends BlockEntity, S extends BlockEntityRenderState> void blockEntityRenderer(
            Supplier<? extends BlockEntityType<T>> type, BlockEntityRendererProvider<T, S> renderer);

    <T extends net.minecraft.world.entity.Entity> void entityRenderer(
            Supplier<? extends net.minecraft.world.entity.EntityType<? extends T>> type,
            net.minecraft.client.renderer.entity.EntityRendererProvider<T> renderer);

    void modelLayer(net.minecraft.client.model.geom.ModelLayerLocation location,
            Supplier<net.minecraft.client.model.geom.builders.LayerDefinition> definition);

    void keyMapping(KeyMapping mapping);

    void blockTint(List<BlockTintSource> tints, List<Supplier<? extends Block>> blocks);

    void hudLayer(Identifier id, BiConsumer<Canvas, Float> renderer);

    /** Has the loader's mod list open {@code factory} from the Config button of {@code modId}, where it has one. */
    void configScreen(String modId, java.util.function.Function<Screen, Screen> factory);

    /** The mod's name as the mod list shows it. */
    String modName(String modId);

    final class Holder {
        private static final ClientPlatform INSTANCE = ServiceLoader
                .load(ClientPlatform.class, ClientPlatform.class.getClassLoader()).findFirst()
                .orElseThrow(() -> new IllegalStateException("Barely Core has no client platform implementation"));

        private Holder() {}
    }
}
