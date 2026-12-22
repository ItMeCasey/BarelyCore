package com.itmecasey.barelycore.api.client;

import com.itmecasey.barelycore.api.client.screen.CoreConfigScreen;
import com.itmecasey.barelycore.api.menu.BarelyCoreMenu;
import com.itmecasey.barelycore.internal.Events;
import com.itmecasey.barelycore.internal.platform.ClientPlatform;
import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;
import net.minecraft.network.chat.Component;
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

    public static <T extends net.minecraft.world.entity.Entity> void entityRenderer(
            Supplier<? extends net.minecraft.world.entity.EntityType<? extends T>> type,
            net.minecraft.client.renderer.entity.EntityRendererProvider<T> renderer) {
        ClientPlatform.get().entityRenderer(Objects.requireNonNull(type, "type"), Objects.requireNonNull(renderer, "renderer"));
    }

    /** A model layer for an entity model, baked by the renderer through its context. */
    public static void modelLayer(net.minecraft.client.model.geom.ModelLayerLocation location,
            Supplier<net.minecraft.client.model.geom.builders.LayerDefinition> definition) {
        ClientPlatform.get().modelLayer(Objects.requireNonNull(location, "location"), Objects.requireNonNull(definition, "definition"));
    }

    /**
     * Draws a block from the {@link com.itmecasey.barelycore.api.look.BlockLook} its
     * {@link com.itmecasey.barelycore.api.look.LookBlockEntity} gives. The block still needs a block state file, for
     * resource checks; any model in it is ignored.
     *
     * @param particle the texture of its break particles
     * @param textures every texture its looks use on boxes, such as {@code mymod:block/pipe_arm}
     * @param models   every block model its looks use
     */
    public static void blockLook(Supplier<? extends Block> block, Identifier particle, java.util.Collection<Identifier> textures,
            java.util.Collection<Identifier> models) {
        com.itmecasey.barelycore.internal.client.look.LookSpec.add(Objects.requireNonNull(block, "block"),
                Objects.requireNonNull(particle, "particle"), textures, models);
    }

    /** The same as {@link #blockLook} for a pipe that takes side parts: it can also draw the parts of every mod. */
    public static void pipeLook(Supplier<? extends Block> block, Identifier particle, java.util.Collection<Identifier> textures,
            java.util.Collection<Identifier> models) {
        blockLook(block, particle, textures, models);
        com.itmecasey.barelycore.internal.client.look.LookSpec.takesParts(block);
    }

    /** Names the box textures and block models a mod's {@link com.itmecasey.barelycore.api.pipe.SidePart}s use, for every pipe. */
    public static void sidePartLook(java.util.Collection<Identifier> textures, java.util.Collection<Identifier> models) {
        com.itmecasey.barelycore.internal.client.look.LookSpec.addPart(textures, models);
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

    /** Registers a block tint source for the given blocks. */
    @SafeVarargs
    public static void blockTint(BlockTintSource tint, Supplier<? extends Block>... blocks) {
        Objects.requireNonNull(tint, "tint");
        Objects.requireNonNull(blocks, "blocks");
        blockTint(List.of(tint), List.of(blocks));
    }

    /** Registers block tint sources for the given blocks. */
    public static void blockTint(List<BlockTintSource> tints, List<Supplier<? extends Block>> blocks) {
        Objects.requireNonNull(tints, "tints");
        Objects.requireNonNull(blocks, "blocks");
        ClientPlatform.get().blockTint(List.copyOf(tints), List.copyOf(blocks));
    }

    /** Registers a HUD overlay layer rendered above vanilla HUD elements with {@code (canvas, partialTick)}. */
    public static void hudLayer(Identifier id, BiConsumer<Canvas, Float> renderer) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(renderer, "renderer");
        ClientPlatform.get().hudLayer(id, renderer);
    }

    /**
     * Gives the mod a Config button in the loader's mod list that opens a screen of the values it defined through
     * {@code BarelyCoreConfigs}. Call it after the mod's configs are registered. The Config button is in NeoForge's and
     * Forge's mod list, and in Fabric's when Mod Menu is installed.
     */
    public static void configScreen(String modId) {
        Objects.requireNonNull(modId, "modId");
        ClientPlatform.get().configScreen(modId, parent -> createConfigScreen(modId, parent));
    }

    /** The screen of the values the mod defined through {@code BarelyCoreConfigs}, to open from a button of the mod's own. */
    public static Screen createConfigScreen(String modId, Screen parent) {
        Objects.requireNonNull(modId, "modId");
        return new CoreConfigScreen(parent, modId, net.minecraft.network.chat.Component.literal(ClientPlatform.get().modName(modId)));
    }

    /** Runs at the end of every client tick. */
    public static void tick(Consumer<Minecraft> listener) {
        Objects.requireNonNull(listener, "listener");
        Events.CLIENT_TICK.add(client -> listener.accept((Minecraft) client));
    }

    /** Runs when the client has joined a world or server. */
    public static void clientJoin(Runnable listener) {
        Events.CLIENT_JOIN.add(Objects.requireNonNull(listener, "listener"));
    }

    /** Runs on the client thread each time resource packs have loaded: at startup, on F3+T and when packs change. */
    public static void resourceReload(Consumer<net.minecraft.server.packs.resources.ResourceManager> listener) {
        Events.CLIENT_RELOAD.add(Objects.requireNonNull(listener, "listener"));
    }

    /** Runs when the client disconnects from a world/server (for clearing cached synced state). */
    public static void clientLeave(Runnable listener) {
        Events.CLIENT_LEAVE.add(Objects.requireNonNull(listener, "listener"));
    }

    /** Listener appending dynamic tooltip lines to items on the client. */
    @FunctionalInterface
    public interface ItemTooltipListener {
        void append(ItemStack stack, Item.TooltipContext context, TooltipFlag flag, List<Component> lines);
    }

    /** Registers a client-side item tooltip listener. */
    public static void itemTooltip(ItemTooltipListener listener) {
        Events.ITEM_TOOLTIP.add(Objects.requireNonNull(listener, "listener"));
    }
}
