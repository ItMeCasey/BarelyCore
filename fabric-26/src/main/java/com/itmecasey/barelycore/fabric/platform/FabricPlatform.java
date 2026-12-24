package com.itmecasey.barelycore.fabric.platform;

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
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectionContext;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuConstructor;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import team.reborn.energy.api.EnergyStorage;

/** The Fabric 26.3 side of the BarelyCore API. Fabric registers immediately, in the order mods call. */
public final class FabricPlatform implements Platform {
    /** Everything exposed through Core, one per lookup. */
    private static final SidedExposures<Storage<ItemVariant>> ITEM_EXPOSURES = new SidedExposures<>(ItemStorage.SIDED, Storage.empty());
    private static final SidedExposures<Storage<FluidVariant>> FLUID_EXPOSURES = new SidedExposures<>(FluidStorage.SIDED, null);
    private static final SidedExposures<EnergyStorage> ENERGY_EXPOSURES = new SidedExposures<>(EnergyStorage.SIDED, null);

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
            Function<Identifier, ? extends I> factory) {
        Registry<T> target = (Registry<T>) BuiltInRegistries.REGISTRY.getValue(registry.identifier());
        if (target == null) throw new IllegalArgumentException("Unknown registry: " + registry.identifier());
        Identifier id = Identifier.fromNamespaceAndPath(modId, name);
        I value = Registry.register(target, id, factory.apply(id));
        return () -> value;
    }

    @Override
    public BarelyCoreConfigs.Builder config(String modId, BarelyCoreConfigs.Side side, String fileName) {
        if (!isModLoaded(modId)) throw new IllegalArgumentException("No loaded mod with ID " + modId);
        return new FabricConfigs(modId, side, fileName);
    }

    @Override
    public <T extends CustomPacketPayload> void playToServer(CustomPacketPayload.Type<T> type,
            StreamCodec<? super RegistryFriendlyByteBuf, T> codec, BiConsumer<T, ServerPlayer> handler) {
        PayloadTypeRegistry.serverboundPlay().register(type, codec);
        ServerPlayNetworking.registerGlobalReceiver(type, (payload, context) -> handler.accept(payload, context.player()));
    }

    @Override
    public <T extends CustomPacketPayload> void playToClient(CustomPacketPayload.Type<T> type,
            StreamCodec<? super RegistryFriendlyByteBuf, T> codec, BiConsumer<T, Player> handler, boolean optional) {
        PayloadTypeRegistry.clientboundPlay().register(type, codec);
        if (client()) FabricClientNetworking.receive(type, handler);
    }

    @Override
    public void sendToServer(CustomPacketPayload payload) {
        FabricClientNetworking.send(payload);
    }

    @Override
    public void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
        ServerPlayNetworking.send(player, payload);
    }

    @Override
    public void sendToTracking(ServerLevel level, BlockPos pos, CustomPacketPayload payload) {
        for (ServerPlayer player : PlayerLookup.tracking(level, pos)) ServerPlayNetworking.send(player, payload);
    }

    @Override
    public void addBiomeFeature(Identifier placedFeatureId, List<String> biomes,
            net.minecraft.world.level.levelgen.GenerationStep.Decoration step) {
        if (biomes.isEmpty()) return;
        ResourceKey<PlacedFeature> placedKey = ResourceKey.create(Registries.PLACED_FEATURE, placedFeatureId);
        BiomeModifications.addFeature(biomeSelector(biomes), step, placedKey);
    }

    private static Predicate<BiomeSelectionContext> biomeSelector(List<String> biomes) {
        List<Predicate<BiomeSelectionContext>> predicates = new ArrayList<>(biomes.size());
        for (String entry : biomes) {
            if (entry.startsWith("#")) {
                TagKey<Biome> tag = TagKey.create(Registries.BIOME, Identifier.parse(entry.substring(1)));
                predicates.add(BiomeSelectors.tag(tag));
            } else {
                ResourceKey<Biome> key = ResourceKey.create(Registries.BIOME, Identifier.parse(entry));
                predicates.add(BiomeSelectors.includeByKey(key));
            }
        }
        Predicate<BiomeSelectionContext> selector = predicates.get(0);
        for (int i = 1; i < predicates.size(); i++) {
            selector = selector.or(predicates.get(i));
        }
        return selector;
    }

    @Override
    public <T extends net.minecraft.world.entity.Mob> void naturalSpawn(Supplier<net.minecraft.world.entity.EntityType<T>> type,
            List<String> biomes, int weight, int minGroup, int maxGroup) {
        if (biomes.isEmpty()) return;
        BiomeModifications.addSpawn(biomeSelector(biomes), type.get().getCategory(), type.get(), weight, minGroup, maxGroup);
    }

    @Override
    public void flammable(Supplier<? extends net.minecraft.world.level.block.Block> block, int igniteOdds, int burnOdds) {
        net.fabricmc.fabric.api.registry.FlammableBlockRegistry.getDefaultInstance().add(block.get(), igniteOdds, burnOdds);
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
    public BarelyCoreFluidStorage itemFluids(ItemStack stack) {
        var storage = ContainerItemContext.ofSingleSlot(
                ContainerStorage.of(new SimpleContainer(stack.copy()), null).getSlot(0)).find(FluidStorage.ITEM);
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
            return container == null ? null : LimitedInventories.of(container, side);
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

    @Override
    public <M extends AbstractContainerMenu, D> Supplier<MenuType<M>> menu(String modId, String name,
            StreamCodec<? super RegistryFriendlyByteBuf, D> codec, BarelyCoreMenu.Factory<M, D> factory) {
        return this.<MenuType<?>, MenuType<M>>register(modId, Registries.MENU, name,
                id -> new ExtendedMenuType<M, D>(factory::create, codec));
    }

    @Override
    public <D> void openMenu(ServerPlayer player, Component title, StreamCodec<? super RegistryFriendlyByteBuf, D> codec,
            D data, MenuConstructor server) {
        player.openMenu(new ExtendedMenuProvider<D>() {
            @Override
            public D getScreenOpeningData(ServerPlayer opener) {
                return data;
            }

            @Override
            public Component getDisplayName() {
                return title;
            }

            @Override
            public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player opener) {
                return server.createMenu(containerId, inventory, opener);
            }
        });
    }

    @Override
    public CreativeModeTab.Builder creativeTab() {
        return FabricCreativeModeTab.builder();
    }

    @Override
    public BarelyCoreFluid fluid(String modId, String name, int rgbTint, boolean withBucket) {
        var fluid = FabricFluids.create(this, modId, name, withBucket);
        if (client()) FabricClientPlatform.fluidModel(fluid, rgbTint);
        return fluid;
    }

    @Override
    public java.nio.file.Path gameDir() {
        return FabricLoader.getInstance().getGameDir();
    }

    @Override
    public void reloadListener(Identifier id, net.minecraft.server.packs.resources.PreparableReloadListener listener) {
        net.fabricmc.fabric.api.resource.v1.ResourceLoader
                .get(net.minecraft.server.packs.PackType.SERVER_DATA)
                .registerReloadListener(id, listener);
    }

    @Override
    public <T> com.itmecasey.barelycore.api.entity.BarelyCoreEntities.Data<T> entityData(String modId, String name,
            com.mojang.serialization.Codec<T> codec, StreamCodec<? super RegistryFriendlyByteBuf, T> sync) {
        var type = net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry.<T>create(
                Identifier.fromNamespaceAndPath(modId, name), builder -> builder.persistent(codec)
                        .syncWith(sync, net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate.all()));
        return new com.itmecasey.barelycore.api.entity.BarelyCoreEntities.Data<T>() {
            @Override
            public T get(net.minecraft.world.entity.Entity entity) {
                return entity.getAttached(type);
            }

            @Override
            public void set(net.minecraft.world.entity.Entity entity, T value) {
                entity.setAttached(type, value);
            }
        };
    }

    @Override
    public <T extends net.minecraft.world.entity.LivingEntity> void entityAttributes(
            Supplier<? extends net.minecraft.world.entity.EntityType<T>> type,
            Supplier<net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder> attributes) {
        net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry.register(type.get(), attributes.get());
    }

    @Override
    public <T extends net.minecraft.world.entity.Mob> void spawnPlacement(Supplier<net.minecraft.world.entity.EntityType<T>> type,
            net.minecraft.world.entity.SpawnPlacementType placement, net.minecraft.world.level.levelgen.Heightmap.Types heightmap,
            net.minecraft.world.entity.SpawnPlacements.SpawnPredicate<T> rule) {
        net.minecraft.world.entity.SpawnPlacements.register(type.get(), placement, heightmap, rule);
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

    /** Nothing to drop: Fabric's lookups ask the block entity every time. */
    @Override
    public void storagesChanged(BlockEntity entity) {}
}
