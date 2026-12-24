package com.itmecasey.barelycore.internal.platform;

import com.itmecasey.barelycore.api.compat.BarelyCoreEnergyStorage;
import com.itmecasey.barelycore.api.compat.BarelyCoreFluidStorage;
import com.itmecasey.barelycore.api.compat.BarelyCoreItemStorage;
import com.itmecasey.barelycore.api.config.BarelyCoreConfigs;
import com.itmecasey.barelycore.api.fluid.BarelyCoreFluid;
import com.itmecasey.barelycore.api.menu.BarelyCoreMenu;
import com.itmecasey.barelycore.api.storage.BarelyCoreBattery;
import com.itmecasey.barelycore.api.storage.BarelyCoreTank;
import java.nio.file.Path;
import java.util.List;
import java.util.ServiceLoader;
import java.util.Set;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuConstructor;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.Container;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** What each loader implements behind the BarelyCore API classes; found through {@code META-INF/services}. */
public interface Platform {
    static Platform get() {
        return Holder.INSTANCE;
    }

    enum BlockAction { BREAK, PLACE, USE }

    /** Posts the loader's event for the action; false when something cancelled it. */
    boolean permits(Player player, BlockPos pos, BlockAction action);

    boolean isModLoaded(String modId);

    <T, I extends T> Supplier<I> register(String modId, ResourceKey<? extends Registry<T>> registry, String name,
            Function<Identifier, ? extends I> factory);

    BarelyCoreConfigs.Builder config(String modId, BarelyCoreConfigs.Side side, String fileName);

    <T extends CustomPacketPayload> void playToServer(CustomPacketPayload.Type<T> type,
            StreamCodec<? super RegistryFriendlyByteBuf, T> codec, BiConsumer<T, ServerPlayer> handler);

    <T extends CustomPacketPayload> void playToClient(CustomPacketPayload.Type<T> type,
            StreamCodec<? super RegistryFriendlyByteBuf, T> codec, BiConsumer<T, Player> handler, boolean optional);

    void sendToServer(CustomPacketPayload payload);

    void sendToPlayer(ServerPlayer player, CustomPacketPayload payload);

    <T extends BlockEntity> BlockEntityType<T> blockEntityType(BiFunction<BlockPos, BlockState, ? extends T> factory,
            Set<Block> blocks);

    BarelyCoreItemStorage items(Level level, BlockPos pos, Direction side);

    BarelyCoreFluidStorage fluids(Level level, BlockPos pos, Direction side);

    BarelyCoreFluid fluid(String modId, String name, int rgbTint, boolean bucket);

    BarelyCoreEnergyStorage energy(Level level, BlockPos pos, Direction side);

    BarelyCoreEnergyStorage heldEnergy(Player player, InteractionHand hand);

    BarelyCoreFluidStorage heldFluids(Player player, InteractionHand hand);

    BarelyCoreFluidStorage itemFluids(ItemStack stack);

    void exposeHeldEnergy(Supplier<? extends Item> item, int capacity, int maxInsert, int maxExtract);

    void exposeHeldFluid(Supplier<? extends Item> item, int capacity);

    void protocolVersion(String namespace, String version);

    <M extends AbstractContainerMenu, D> Supplier<MenuType<M>> menu(String modId, String name,
            StreamCodec<? super RegistryFriendlyByteBuf, D> codec, BarelyCoreMenu.Factory<M, D> factory);

    <D> void openMenu(ServerPlayer player, Component title, StreamCodec<? super RegistryFriendlyByteBuf, D> codec, D data,
            MenuConstructor server);

    CreativeModeTab.Builder creativeTab();

    void sendToTracking(ServerLevel level, BlockPos pos, CustomPacketPayload payload);

    <T extends BlockEntity> void exposeItems(Supplier<? extends BlockEntityType<T>> type,
            BiFunction<? super T, Direction, ? extends Container> storage);

    <T extends BlockEntity> void exposeFluids(Supplier<? extends BlockEntityType<T>> type,
            BiFunction<? super T, Direction, BarelyCoreTank> storage);

    <T extends BlockEntity> void exposeEnergy(Supplier<? extends BlockEntityType<T>> type,
            BiFunction<? super T, Direction, BarelyCoreBattery> storage);

    /** Drops whatever other mods cached about a block entity's storages. */
    void storagesChanged(BlockEntity entity);

    <T extends BlockEntity> void exposeFluidStorage(Supplier<? extends BlockEntityType<T>> type,
            BiFunction<? super T, Direction, ? extends BarelyCoreFluidStorage> storage);

    <T extends BlockEntity> void exposeEnergyStorage(Supplier<? extends BlockEntityType<T>> type,
            BiFunction<? super T, Direction, ? extends BarelyCoreEnergyStorage> storage);

    /** Attaches a placed feature to matching biome tags ({@code #tag}) or IDs on loaders that require runtime hooks (Fabric). */
    default void addBiomeFeature(Identifier placedFeatureId, List<String> biomes) {
        addBiomeFeature(placedFeatureId, biomes, net.minecraft.world.level.levelgen.GenerationStep.Decoration.VEGETAL_DECORATION);
    }

    /** Attaches a placed feature to matching biome tags or IDs in the given generation step (Fabric runtime hook). */
    default void addBiomeFeature(Identifier placedFeatureId, List<String> biomes,
            net.minecraft.world.level.levelgen.GenerationStep.Decoration step) { }

    /** Registers flammability odds for a block on loaders that expose a runtime registry (Fabric). */
    default void flammable(Supplier<? extends Block> block, int igniteOdds, int burnOdds) { }

    /** Returns the game instance directory (for finding folders like {@code kubejs/}). */
    Path gameDir();

    /** Registers a server datapack reload listener immediately on loaders without a reload event (Fabric). */
    default void reloadListener(Identifier id, PreparableReloadListener listener) { }

    <T extends net.minecraft.world.entity.LivingEntity> void entityAttributes(
            Supplier<? extends net.minecraft.world.entity.EntityType<T>> type,
            Supplier<net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder> attributes);

    <T extends net.minecraft.world.entity.Mob> void spawnPlacement(Supplier<net.minecraft.world.entity.EntityType<T>> type,
            net.minecraft.world.entity.SpawnPlacementType placement, net.minecraft.world.level.levelgen.Heightmap.Types heightmap,
            net.minecraft.world.entity.SpawnPlacements.SpawnPredicate<T> rule);

    <T> com.itmecasey.barelycore.api.entity.BarelyCoreEntities.Data<T> entityData(String modId, String name,
            com.mojang.serialization.Codec<T> codec, StreamCodec<? super RegistryFriendlyByteBuf, T> sync);

    /** Adds a natural spawn on loaders that require a runtime hook (Fabric). */
    default <T extends net.minecraft.world.entity.Mob> void naturalSpawn(Supplier<net.minecraft.world.entity.EntityType<T>> type,
            List<String> biomes, int weight, int minGroup, int maxGroup) { }

    final class Holder {
        private static final Platform INSTANCE = ServiceLoader.load(Platform.class, Platform.class.getClassLoader())
                .findFirst().orElseThrow(() -> new IllegalStateException("Barely Core has no platform implementation"));

        private Holder() {}
    }
}
