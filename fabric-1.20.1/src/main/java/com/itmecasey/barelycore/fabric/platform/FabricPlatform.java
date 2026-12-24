package com.itmecasey.barelycore.fabric.platform;

import com.itmecasey.barelycore.internal.Ids;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import java.util.Map;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import com.itmecasey.barelycore.api.network.BarelyCorePayload;
import com.itmecasey.barelycore.api.network.PayloadCodec;
import com.itmecasey.barelycore.api.network.PayloadType;
import com.itmecasey.barelycore.api.compat.BarelyCoreEnergyStorage;
import com.itmecasey.barelycore.api.compat.BarelyCoreFabric;
import com.itmecasey.barelycore.api.compat.BarelyCoreFluidStorage;
import com.itmecasey.barelycore.api.compat.BarelyCoreItemStorage;
import com.itmecasey.barelycore.api.config.BarelyCoreConfigs;
import com.itmecasey.barelycore.api.fluid.BarelyCoreFluid;
import com.itmecasey.barelycore.api.menu.BarelyCoreMenu;
import com.itmecasey.barelycore.api.storage.BarelyCoreBattery;
import com.itmecasey.barelycore.api.storage.BarelyCoreTank;
import com.itmecasey.barelycore.internal.platform.Platform;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Supplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.item.InventoryStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuConstructor;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import team.reborn.energy.api.EnergyStorage;

/** The Fabric 26.3 side of the BarelyCore API. Fabric registers immediately, in the order mods call. */
public final class FabricPlatform implements Platform {
    /** Everything exposed through Core, one per lookup. */
    private static final SidedExposures<Storage<ItemVariant>> ITEM_EXPOSURES = new SidedExposures<>(ItemStorage.SIDED, Storage.empty());
    private static final SidedExposures<Storage<FluidVariant>> FLUID_EXPOSURES = new SidedExposures<>(FluidStorage.SIDED, null);
    private static final SidedExposures<EnergyStorage> ENERGY_EXPOSURES = new SidedExposures<>(EnergyStorage.SIDED, null);

    @Override
    public <T extends net.minecraft.world.entity.LivingEntity> void entityAttributes(
            java.util.function.Supplier<? extends net.minecraft.world.entity.EntityType<T>> type,
            java.util.function.Supplier<net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder> attributes) {
        net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry.register(type.get(), attributes.get());
    }

    @Override
    public <T extends net.minecraft.world.entity.Mob> void spawnPlacement(java.util.function.Supplier<net.minecraft.world.entity.EntityType<T>> type,
            net.minecraft.world.entity.SpawnPlacements.Type placement, net.minecraft.world.level.levelgen.Heightmap.Types heightmap,
            net.minecraft.world.entity.SpawnPlacements.SpawnPredicate<T> rule) {
        net.minecraft.world.entity.SpawnPlacements.register(type.get(), placement, heightmap, rule);
    }

    @Override
    public net.minecraft.world.item.Item spawnEgg(
            java.util.function.Supplier<? extends net.minecraft.world.entity.EntityType<? extends net.minecraft.world.entity.Mob>> type,
            int baseColor, int spotColor) {
        return new net.minecraft.world.item.SpawnEggItem(type.get(), baseColor, spotColor, new net.minecraft.world.item.Item.Properties());
    }

    private static boolean client() {
        return FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT;
    }

    @Override
    public boolean isModLoaded(String modId) {
        return FabricLoader.getInstance().isModLoaded(modId);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T, I extends T> Supplier<I> register(String modId, ResourceKey<? extends Registry<T>> registry, String name,
            Function<ResourceLocation, ? extends I> factory) {
        Registry<T> target = (Registry<T>) BuiltInRegistries.REGISTRY.get(registry.location());
        if (target == null) throw new IllegalArgumentException("Unknown registry: " + registry.location());
        ResourceLocation id = Ids.of(modId, name);
        I value = Registry.register(target, id, factory.apply(id));
        return () -> value;
    }

    @Override
    public BarelyCoreConfigs.Builder config(String modId, BarelyCoreConfigs.Side side, String fileName) {
        if (!isModLoaded(modId)) throw new IllegalArgumentException("No loaded mod with ID " + modId);
        return new FabricConfigs(modId, side, fileName);
    }

    /** The codec each payload type was registered with. */
    private static final java.util.Map<PayloadType<?>, PayloadCodec<?>> CODECS = new java.util.concurrent.ConcurrentHashMap<>();

    @Override
    public <T extends BarelyCorePayload> void playToServer(PayloadType<T> type,
            PayloadCodec<T> codec, BiConsumer<T, ServerPlayer> handler) {
        CODECS.put(type, codec);
        ServerPlayNetworking.registerGlobalReceiver(type.id(), (server, player, listener, buffer, sender) -> {
            T payload = codec.decode(buffer);
            server.execute(() -> handler.accept(payload, player));
        });
    }

    @Override
    public <T extends BarelyCorePayload> void playToClient(PayloadType<T> type,
            PayloadCodec<T> codec, BiConsumer<T, Player> handler, boolean optional) {
        CODECS.put(type, codec);
        if (client()) FabricClientNetworking.receive(type, codec, handler);
    }

    @Override
    @SuppressWarnings("unchecked")
    public void sendToServer(BarelyCorePayload payload) {
        FabricClientNetworking.send((PayloadType<BarelyCorePayload>) payload.type(),
                (PayloadCodec<BarelyCorePayload>) codec(payload), payload);
    }

    @Override
    public void sendToPlayer(ServerPlayer player, BarelyCorePayload payload) {
        ServerPlayNetworking.send(player, payload.type().id(), write(payload));
    }

    @Override
    public void sendToTracking(ServerLevel level, BlockPos pos, BarelyCorePayload payload) {
        for (ServerPlayer player : PlayerLookup.tracking(level, pos)) sendToPlayer(player, payload);
    }

    private static PayloadCodec<?> codec(BarelyCorePayload payload) {
        var codec = CODECS.get(payload.type());
        if (codec == null) throw new IllegalStateException("Unregistered payload " + payload.type().id());
        return codec;
    }

    @SuppressWarnings("unchecked")
    static net.minecraft.network.FriendlyByteBuf write(BarelyCorePayload payload) {
        var buffer = net.fabricmc.fabric.api.networking.v1.PacketByteBufs.create();
        ((PayloadCodec<BarelyCorePayload>) codec(payload)).encode(buffer, payload);
        return buffer;
    }

    @Override
    public void protocolVersion(String namespace, String version) {
        // Fabric payloads carry no version.
    }

    @Override
    public <T extends BlockEntity> BlockEntityType<T> blockEntityType(
            java.util.function.BiFunction<BlockPos, net.minecraft.world.level.block.state.BlockState, ? extends T> factory,
            java.util.Set<net.minecraft.world.level.block.Block> blocks) {
        return net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder
                .<T>create(factory::apply, blocks.toArray(net.minecraft.world.level.block.Block[]::new)).build();
    }

    @Override
    public BarelyCoreItemStorage items(Level level, BlockPos pos, Direction side) {
        var storage = ItemStorage.SIDED.find(level, pos, side);
        // the empty storage is how Fabric is told that a side is closed
        return storage == null || storage == Storage.<ItemVariant>empty() ? null : BarelyCoreFabric.items(storage);
    }

    @Override
    public BarelyCoreFluidStorage fluids(Level level, BlockPos pos, Direction side) {
        var storage = FluidStorage.SIDED.find(level, pos, side);
        return storage == null ? null : BarelyCoreFabric.fluids(storage);
    }

    @Override
    public BarelyCoreEnergyStorage energy(Level level, BlockPos pos, Direction side) {
        var storage = EnergyStorage.SIDED.find(level, pos, side);
        return storage == null ? null : BarelyCoreFabric.energy(storage);
    }

    @Override
    public BarelyCoreEnergyStorage heldEnergy(Player player, InteractionHand hand) {
        var storage = ContainerItemContext.forPlayerInteraction(player, hand).find(EnergyStorage.ITEM);
        return storage == null ? null : BarelyCoreFabric.energy(storage);
    }

    @Override
    public BarelyCoreFluidStorage heldFluids(Player player, InteractionHand hand) {
        var storage = ContainerItemContext.forPlayerInteraction(player, hand).find(FluidStorage.ITEM);
        return storage == null ? null : BarelyCoreFabric.fluids(storage);
    }

    @Override
    public void exposeHeldEnergy(Supplier<? extends Item> item, int capacity, int maxInsert, int maxExtract) {
        EnergyStorage.ITEM.registerForItems((stack, context) ->
                new FabricStorageViews.HeldEnergy(context, capacity, maxInsert, maxExtract), item.get());
    }

    @Override
    public void exposeHeldFluid(Supplier<? extends Item> item, int capacity) {
        FluidStorage.ITEM.registerForItems((stack, context) ->
                new FabricStorageViews.HeldFluid(context, capacity), item.get());
    }

    @Override
    public <T extends BlockEntity> void exposeItems(Supplier<? extends BlockEntityType<T>> type,
            BiFunction<? super T, Direction, ? extends Container> storage) {
        ITEM_EXPOSURES.add(type.get(), (entity, side) -> {
            Container container = storage.apply(entity, side);
            return container == null ? null : InventoryStorage.of(container, side);
        });
    }

    @Override
    public <T extends BlockEntity> void exposeFluids(Supplier<? extends BlockEntityType<T>> type,
            BiFunction<? super T, Direction, BarelyCoreTank> storage) {
        FLUID_EXPOSURES.add(type.get(), (entity, side) -> {
            BarelyCoreTank tank = storage.apply(entity, side);
            return tank == null ? null : tank.view(FabricStorageViews.Tank::new);
        });
    }

    @Override
    public <T extends BlockEntity> void exposeEnergy(Supplier<? extends BlockEntityType<T>> type,
            BiFunction<? super T, Direction, BarelyCoreBattery> storage) {
        ENERGY_EXPOSURES.add(type.get(), (entity, side) -> {
            BarelyCoreBattery battery = storage.apply(entity, side);
            return battery == null ? null : battery.view(FabricStorageViews.Battery::new);
        });
    }

    @Override
    public <M extends AbstractContainerMenu, D> Supplier<MenuType<M>> menu(String modId, String name,
            PayloadCodec<D> codec, BarelyCoreMenu.Factory<M, D> factory) {
        return this.<MenuType<?>, MenuType<M>>register(modId, Registries.MENU, name,
                id -> new ExtendedScreenHandlerType<M>((containerId, inventory, buffer) ->
                        factory.create(containerId, inventory, codec.decode(buffer))));
    }

    @Override
    public <D> void openMenu(ServerPlayer player, Component title, PayloadCodec<D> codec,
            D data, MenuConstructor server) {
        player.openMenu(new ExtendedScreenHandlerFactory() {
            @Override
            public void writeScreenOpeningData(ServerPlayer opening, net.minecraft.network.FriendlyByteBuf buffer) {
                codec.encode(buffer, data);
            }

            @Override
            public Component getDisplayName() {
                return title;
            }

            @Override
            public AbstractContainerMenu createMenu(int containerId, net.minecraft.world.entity.player.Inventory inventory, Player opener) {
                return server.createMenu(containerId, inventory, opener);
            }
        });
    }

    @Override
    public CreativeModeTab.Builder creativeTab() {
        return FabricItemGroup.builder();
    }

    @Override
    public BarelyCoreFluid fluid(String modId, String name, int rgbTint, boolean withBucket) {
        var fluid = FabricFluids.create(this, modId, name, withBucket);
        if (client()) FabricClientPlatform.fluidModel(fluid.source().get(), fluid.flowing().get(), rgbTint);
        return fluid;
    }

    @Override
    public java.nio.file.Path gameDir() {
        return FabricLoader.getInstance().getGameDir();
    }

    @Override
    public void reloadListener(ResourceLocation id, net.minecraft.server.packs.resources.PreparableReloadListener listener) {
        net.fabricmc.fabric.api.resource.ResourceManagerHelper.get(net.minecraft.server.packs.PackType.SERVER_DATA)
                .registerReloadListener(new net.fabricmc.fabric.api.resource.IdentifiableResourceReloadListener() {
                    @Override
                    public ResourceLocation getFabricId() {
                        return id;
                    }

                    @Override
                    public java.util.concurrent.CompletableFuture<Void> reload(
                            net.minecraft.server.packs.resources.PreparableReloadListener.PreparationBarrier barrier,
                            net.minecraft.server.packs.resources.ResourceManager manager,
                            net.minecraft.util.profiling.ProfilerFiller prepareProfiler,
                            net.minecraft.util.profiling.ProfilerFiller applyProfiler,
                            java.util.concurrent.Executor prepareExecutor,
                            java.util.concurrent.Executor applyExecutor) {
                        return listener.reload(barrier, manager, prepareProfiler, applyProfiler, prepareExecutor, applyExecutor);
                    }
                });
    }

    @Override
    public void addBiomeFeature(ResourceLocation placedFeatureId, java.util.List<String> biomes,
            net.minecraft.world.level.levelgen.GenerationStep.Decoration step) {
        if (biomes.isEmpty()) return;
        ResourceKey<net.minecraft.world.level.levelgen.placement.PlacedFeature> placedKey =
                ResourceKey.create(Registries.PLACED_FEATURE, placedFeatureId);
        java.util.List<java.util.function.Predicate<net.fabricmc.fabric.api.biome.v1.BiomeSelectionContext>> predicates =
                new java.util.ArrayList<>(biomes.size());
        for (String entry : biomes) {
            if (entry.startsWith("#")) {
                net.minecraft.tags.TagKey<net.minecraft.world.level.biome.Biome> tag =
                        net.minecraft.tags.TagKey.create(Registries.BIOME, Ids.parse(entry.substring(1)));
                predicates.add(net.fabricmc.fabric.api.biome.v1.BiomeSelectors.tag(tag));
            } else {
                ResourceKey<net.minecraft.world.level.biome.Biome> key =
                        ResourceKey.create(Registries.BIOME, Ids.parse(entry));
                predicates.add(net.fabricmc.fabric.api.biome.v1.BiomeSelectors.includeByKey(key));
            }
        }
        java.util.function.Predicate<net.fabricmc.fabric.api.biome.v1.BiomeSelectionContext> selector = predicates.get(0);
        for (int i = 1; i < predicates.size(); i++) {
            selector = selector.or(predicates.get(i));
        }
        net.fabricmc.fabric.api.biome.v1.BiomeModifications.addFeature(selector, step, placedKey);
    }

    @Override
    public void flammable(Supplier<? extends net.minecraft.world.level.block.Block> block, int igniteOdds, int burnOdds) {
        net.fabricmc.fabric.api.registry.FlammableBlockRegistry.getDefaultInstance().add(block.get(), igniteOdds, burnOdds);
    }

    @Override
    public boolean permits(Player player, BlockPos pos, BlockAction action) {
        Level level = player.level();
        var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos),
                Direction.UP, pos, false);
        var hand = InteractionHand.MAIN_HAND;
        if (action == BlockAction.BREAK) {
            return net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.BEFORE.invoker().beforeBlockBreak(
                    level, player, pos, level.getBlockState(pos), level.getBlockEntity(pos));
        }
        return net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.invoker().interact(player, level, hand, hit)
                != net.minecraft.world.InteractionResult.FAIL;
    }

    @Override
    public <T extends BlockEntity> void exposeFluidStorage(Supplier<? extends BlockEntityType<T>> type,
            BiFunction<? super T, Direction, ? extends BarelyCoreFluidStorage> storage) {
        Map<BarelyCoreFluidStorage, Storage<FluidVariant>> views = new WeakHashMap<>();
        FLUID_EXPOSURES.add(type.get(), (entity, side) -> {
            BarelyCoreFluidStorage found = storage.apply(entity, side);
            if (found == null) return null;
            if (found instanceof BarelyCoreTank tank) return tank.view(FabricStorageViews.Tank::new);
            synchronized (views) {
                return views.computeIfAbsent(found, FabricStorageViews.FluidStorageView::new);
            }
        });
    }

    @Override
    public <T extends BlockEntity> void exposeEnergyStorage(Supplier<? extends BlockEntityType<T>> type,
            BiFunction<? super T, Direction, ? extends BarelyCoreEnergyStorage> storage) {
        Map<BarelyCoreEnergyStorage, EnergyStorage> views = new WeakHashMap<>();
        ENERGY_EXPOSURES.add(type.get(), (entity, side) -> {
            BarelyCoreEnergyStorage found = storage.apply(entity, side);
            if (found == null) return null;
            if (found instanceof BarelyCoreBattery battery) return battery.view(FabricStorageViews.Battery::new);
            synchronized (views) {
                return views.computeIfAbsent(found, FabricStorageViews.EnergyStorageView::new);
            }
        });
    }

    /** Nothing to drop: Fabric's lookups ask the block entity every time. */
    @Override
    public void storagesChanged(BlockEntity entity) {}

    @Override
    public BarelyCoreFluidStorage itemFluids(ItemStack stack) {
        var storage = ContainerItemContext.ofSingleSlot(
                InventoryStorage.of(new SimpleContainer(stack.copy()), null).getSlot(0)).find(FluidStorage.ITEM);
        return storage == null ? null : BarelyCoreFabric.fluids(storage);
    }
}
