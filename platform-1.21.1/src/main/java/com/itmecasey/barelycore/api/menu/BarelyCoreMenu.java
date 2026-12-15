package com.itmecasey.barelycore.api.menu;

import com.itmecasey.barelycore.internal.platform.Platform;
import java.util.Objects;
import java.util.function.Supplier;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuConstructor;
import net.minecraft.world.inventory.MenuType;

/**
 * A menu type that sends opening data (a block position, a mode) to the client. Register while the mod is being
 * constructed, open it on the server with {@link #open}, and attach its screen with
 * {@code BarelyCoreClient.screen}. A menu that needs no data is an ordinary vanilla menu type.
 */
public final class BarelyCoreMenu<M extends AbstractContainerMenu, D> {
    /** Builds the client's copy of the menu from the data the server sent. */
    @FunctionalInterface
    public interface Factory<M, D> {
        M create(int containerId, Inventory inventory, D data);
    }

    private final Supplier<MenuType<M>> type;
    private final StreamCodec<? super RegistryFriendlyByteBuf, D> codec;

    private BarelyCoreMenu(Supplier<MenuType<M>> type, StreamCodec<? super RegistryFriendlyByteBuf, D> codec) {
        this.type = type;
        this.codec = codec;
    }

    public static <M extends AbstractContainerMenu, D> BarelyCoreMenu<M, D> register(String modId, String name,
            StreamCodec<? super RegistryFriendlyByteBuf, D> codec, Factory<M, D> factory) {
        Objects.requireNonNull(codec, "codec");
        Objects.requireNonNull(factory, "factory");
        return new BarelyCoreMenu<>(Platform.get().menu(modId, name, codec, factory), codec);
    }

    /** The registered type, for the menu's own constructor. */
    public MenuType<M> type() {
        return type.get();
    }

    /** Opens the menu for a player; {@code server} builds the server's copy and {@code data} goes to the client. */
    public void open(ServerPlayer player, Component title, D data, MenuConstructor server) {
        Platform.get().openMenu(Objects.requireNonNull(player, "player"), Objects.requireNonNull(title, "title"), codec,
                Objects.requireNonNull(data, "data"), Objects.requireNonNull(server, "server"));
    }
}
