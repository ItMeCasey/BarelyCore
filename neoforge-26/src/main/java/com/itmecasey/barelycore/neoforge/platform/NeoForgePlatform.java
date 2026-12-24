package com.itmecasey.barelycore.neoforge.platform;

import com.itmecasey.barelycore.api.compat.BarelyCoreEnergyStorage;
import com.itmecasey.barelycore.api.compat.BarelyCoreFluidStorage;
import com.itmecasey.barelycore.api.compat.BarelyCoreItemStorage;
import com.itmecasey.barelycore.api.compat.BarelyCoreNeoForge;
import com.itmecasey.barelycore.api.config.BarelyCoreConfigs;
import com.itmecasey.barelycore.api.fluid.BarelyCoreFluid;
import com.itmecasey.barelycore.api.storage.BarelyCoreBattery;
import com.itmecasey.barelycore.api.storage.BarelyCoreTank;
import com.itmecasey.barelycore.internal.platform.Platform;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import com.itmecasey.barelycore.api.menu.BarelyCoreMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MenuConstructor;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.energy.ItemAccessEnergyHandler;
import com.itmecasey.barelycore.internal.HeldComponents;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.VanillaContainerWrapper;
import net.neoforged.neoforge.transfer.item.WorldlyContainerWrapper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The NeoForge 26.3 side of the BarelyCore API. Mods are constructed in parallel, so shared state is locked. */
public final class NeoForgePlatform implements Platform {
    /** A fluid whose client appearance Core registers. */
    record Tinted(Supplier<FlowingFluid> source, Supplier<FlowingFluid> flowing, int tint, Identifier bucketId) {}

    private static final Map<String, DeferredRegister<?>> REGISTERS = new HashMap<>();
    private static final List<Consumer<RegisterPayloadHandlersEvent>> PAYLOADS = new ArrayList<>();
    private static final List<Tinted> FLUIDS = new ArrayList<>();

    private static final List<Consumer<RegisterCapabilitiesEvent>> CAPABILITIES = new ArrayList<>();

    /** Core's own mod bus listener: offers every storage queued during mod construction. */
    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        synchronized (CAPABILITIES) {
            CAPABILITIES.forEach(capability -> capability.accept(event));
        }
    }

    private static final Map<String, String> VERSIONS = new HashMap<>();

    private static final List<Consumer<net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent>> ATTRIBUTES = new ArrayList<>();
    private static final List<Consumer<net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent>> PLACEMENTS = new ArrayList<>();

    /** Core's own mod bus listeners: hand over the attributes and spawn placements queued during mod construction. */
    public static void registerEntities(IEventBus modBus) {
        modBus.addListener((net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent event) -> {
            synchronized (ATTRIBUTES) {
                ATTRIBUTES.forEach(entry -> entry.accept(event));
            }
        });
        modBus.addListener((net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent event) -> {
            synchronized (PLACEMENTS) {
                PLACEMENTS.forEach(entry -> entry.accept(event));
            }
        });
    }

    @Override
    public <T> com.itmecasey.barelycore.api.entity.BarelyCoreEntities.Data<T> entityData(String modId, String name,
            com.mojang.serialization.Codec<T> codec, StreamCodec<? super RegistryFriendlyByteBuf, T> sync) {
        var type = register(modId, net.neoforged.neoforge.registries.NeoForgeRegistries.Keys.ATTACHMENT_TYPES, name,
                id -> net.neoforged.neoforge.attachment.AttachmentType.<T>builder(() -> {
                    throw new IllegalStateException("No default for " + id);
                }).serialize(codec.fieldOf("value")).sync(sync).build());
        return new com.itmecasey.barelycore.api.entity.BarelyCoreEntities.Data<T>() {
            @Override
            public T get(net.minecraft.world.entity.Entity entity) {
                return entity.getExistingData(type.get()).orElse(null);
            }

            @Override
            public void set(net.minecraft.world.entity.Entity entity, T value) {
                entity.setData(type.get(), value);
            }
        };
    }

    @Override
    public <T extends net.minecraft.world.entity.LivingEntity> void entityAttributes(
            Supplier<? extends net.minecraft.world.entity.EntityType<T>> type,
            Supplier<net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder> attributes) {
        synchronized (ATTRIBUTES) {
            ATTRIBUTES.add(event -> event.put(type.get(), attributes.get().build()));
        }
    }

    @Override
    public <T extends net.minecraft.world.entity.Mob> void spawnPlacement(Supplier<net.minecraft.world.entity.EntityType<T>> type,
            net.minecraft.world.entity.SpawnPlacementType placement, net.minecraft.world.level.levelgen.Heightmap.Types heightmap,
            net.minecraft.world.entity.SpawnPlacements.SpawnPredicate<T> rule) {
        synchronized (PLACEMENTS) {
            PLACEMENTS.add(event -> event.register(type.get(), placement, heightmap, rule,
                    net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent.Operation.REPLACE));
        }
    }

    private static net.neoforged.neoforge.network.registration.PayloadRegistrar registrar(
            RegisterPayloadHandlersEvent event, CustomPacketPayload.Type<?> type) {
        synchronized (VERSIONS) {
            return event.registrar(VERSIONS.getOrDefault(type.id().getNamespace(), "1"));
        }
    }

    private static void capability(Consumer<RegisterCapabilitiesEvent> registration) {
        synchronized (CAPABILITIES) {
            CAPABILITIES.add(registration);
        }
    }

    static List<Tinted> fluidsToDraw() {
        synchronized (FLUIDS) {
            return List.copyOf(FLUIDS);
        }
    }

    static Map<Identifier, Integer> tintedBuckets() {
        synchronized (FLUIDS) {
            Map<Identifier, Integer> buckets = new LinkedHashMap<>();
            for (Tinted fluid : FLUIDS) {
                if (fluid.bucketId() != null) buckets.put(fluid.bucketId(), fluid.tint());
            }
            return Map.copyOf(buckets);
        }
    }

    /** Core's own mod bus listener: registers every payload queued during mod construction. */
    public static void registerPayloads(RegisterPayloadHandlersEvent event) {
        synchronized (PAYLOADS) {
            PAYLOADS.forEach(payload -> payload.accept(event));
        }
    }

    private static ModContainer container(String modId) {
        return ModList.get().getModContainerById(modId)
                .orElseThrow(() -> new IllegalArgumentException("No loaded mod with ID " + modId));
    }

    private static IEventBus bus(String modId) {
        return java.util.Objects.requireNonNull(container(modId).getEventBus(), "mod event bus");
    }

    @Override
    public boolean isModLoaded(String modId) {
        ModList mods = ModList.get();
        return mods != null && mods.isLoaded(modId);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T, I extends T> Supplier<I> register(String modId, ResourceKey<? extends Registry<T>> registry, String name,
            Function<Identifier, ? extends I> factory) {
        synchronized (REGISTERS) {
            var deferred = (DeferredRegister<T>) REGISTERS.computeIfAbsent(registry.identifier() + "|" + modId, key -> {
                DeferredRegister<T> created = DeferredRegister.create(registry, modId);
                created.register(bus(modId));
                return created;
            });
            return deferred.register(name, factory);
        }
    }

    @Override
    public BarelyCoreConfigs.Builder config(String modId, BarelyCoreConfigs.Side side, String fileName) {
        return new NeoForgeConfigBuilder(container(modId), side, fileName);
    }

    @Override
    public <T extends CustomPacketPayload> void playToServer(CustomPacketPayload.Type<T> type,
            StreamCodec<? super RegistryFriendlyByteBuf, T> codec, BiConsumer<T, ServerPlayer> handler) {
        synchronized (PAYLOADS) {
            PAYLOADS.add(event -> registrar(event, type).playToServer(type, codec,
                    (payload, context) -> handler.accept(payload, (ServerPlayer) context.player())));
        }
    }

    @Override
    public <T extends CustomPacketPayload> void playToClient(CustomPacketPayload.Type<T> type,
            StreamCodec<? super RegistryFriendlyByteBuf, T> codec, BiConsumer<T, Player> handler, boolean optional) {
        synchronized (PAYLOADS) {
            PAYLOADS.add(event -> {
                var registrar = registrar(event, type);
                if (optional) registrar = registrar.optional();
                registrar.playToClient(type, codec, (payload, context) -> handler.accept(payload, context.player()));
            });
        }
    }

    @Override
    public void sendToServer(CustomPacketPayload payload) {
        ClientPacketDistributor.sendToServer(payload);
    }

    @Override
    public void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
        PacketDistributor.sendToPlayer(player, payload);
    }

    @Override
    public <T extends BlockEntity> BlockEntityType<T> blockEntityType(
            java.util.function.BiFunction<BlockPos, net.minecraft.world.level.block.state.BlockState, ? extends T> factory,
            java.util.Set<net.minecraft.world.level.block.Block> blocks) {
        return new BlockEntityType<>(factory::apply, blocks);
    }

    @Override
    public BarelyCoreItemStorage items(Level level, BlockPos pos, Direction side) {
        var handler = level.getCapability(Capabilities.Item.BLOCK, pos, side);
        return handler == null ? null : BarelyCoreNeoForge.items(handler);
    }

    @Override
    public BarelyCoreFluidStorage fluids(Level level, BlockPos pos, Direction side) {
        var handler = level.getCapability(Capabilities.Fluid.BLOCK, pos, side);
        return handler == null ? null : BarelyCoreNeoForge.fluids(handler);
    }

    @Override
    public BarelyCoreEnergyStorage energy(Level level, BlockPos pos, Direction side) {
        var handler = level.getCapability(Capabilities.Energy.BLOCK, pos, side);
        return handler == null ? null : BarelyCoreNeoForge.energy(handler);
    }

    @Override
    public <T extends BlockEntity> void exposeItems(Supplier<? extends BlockEntityType<T>> type,
            BiFunction<? super T, Direction, ? extends Container> storage) {
        capability(event -> event.registerBlockEntity(Capabilities.Item.BLOCK, type.get(), (entity, side) -> {
            Container container = storage.apply(entity, side);
            if (container == null) return null;
            return container instanceof WorldlyContainer sided && side != null
                    ? new WorldlyContainerWrapper(sided, side) : VanillaContainerWrapper.of(container);
        }));
    }

    @Override
    public <T extends BlockEntity> void exposeFluids(Supplier<? extends BlockEntityType<T>> type,
            BiFunction<? super T, Direction, BarelyCoreTank> storage) {
        capability(event -> event.registerBlockEntity(Capabilities.Fluid.BLOCK, type.get(), (entity, side) -> {
            BarelyCoreTank tank = storage.apply(entity, side);
            return tank == null ? null : tank.view(NeoForgeStorageViews.Tank::new);
        }));
    }

    @Override
    public <T extends BlockEntity> void exposeEnergy(Supplier<? extends BlockEntityType<T>> type,
            BiFunction<? super T, Direction, BarelyCoreBattery> storage) {
        capability(event -> event.registerBlockEntity(Capabilities.Energy.BLOCK, type.get(), (entity, side) -> {
            BarelyCoreBattery battery = storage.apply(entity, side);
            return battery == null ? null : battery.view(NeoForgeStorageViews.Battery::new);
        }));
    }

    @Override
    public <T extends BlockEntity> void exposeFluidStorage(Supplier<? extends BlockEntityType<T>> type,
            BiFunction<? super T, Direction, ? extends BarelyCoreFluidStorage> storage) {
        Map<BarelyCoreFluidStorage, ResourceHandler<FluidResource>> views = new WeakHashMap<>();
        capability(event -> event.registerBlockEntity(Capabilities.Fluid.BLOCK, type.get(), (entity, side) -> {
            BarelyCoreFluidStorage found = storage.apply(entity, side);
            if (found == null) return null;
            if (found instanceof BarelyCoreTank tank) return tank.view(NeoForgeStorageViews.Tank::new);
            synchronized (views) {
                return views.computeIfAbsent(found, NeoForgeStorageViews.FluidStorage::new);
            }
        }));
    }

    @Override
    public <T extends BlockEntity> void exposeEnergyStorage(Supplier<? extends BlockEntityType<T>> type,
            BiFunction<? super T, Direction, ? extends BarelyCoreEnergyStorage> storage) {
        Map<BarelyCoreEnergyStorage, EnergyHandler> views = new WeakHashMap<>();
        capability(event -> event.registerBlockEntity(Capabilities.Energy.BLOCK, type.get(), (entity, side) -> {
            BarelyCoreEnergyStorage found = storage.apply(entity, side);
            if (found == null) return null;
            if (found instanceof BarelyCoreBattery battery) return battery.view(NeoForgeStorageViews.Battery::new);
            synchronized (views) {
                return views.computeIfAbsent(found, NeoForgeStorageViews.EnergyStorageView::new);
            }
        }));
    }

    @Override
    public BarelyCoreEnergyStorage heldEnergy(Player player, InteractionHand hand) {
        var handler = ItemAccess.forPlayerInteraction(player, hand).getCapability(Capabilities.Energy.ITEM);
        return handler == null ? null : BarelyCoreNeoForge.energy(handler);
    }

    @Override
    public BarelyCoreFluidStorage heldFluids(Player player, InteractionHand hand) {
        var handler = ItemAccess.forPlayerInteraction(player, hand).oneByOne().getCapability(Capabilities.Fluid.ITEM);
        return handler == null ? null : BarelyCoreNeoForge.fluids(handler);
    }

    @Override
    public BarelyCoreFluidStorage itemFluids(ItemStack stack) {
        var access = ItemAccess.forHandlerIndex(VanillaContainerWrapper.of(new SimpleContainer(stack.copy())), 0);
        var handler = access.getCapability(Capabilities.Fluid.ITEM);
        return handler == null ? null : BarelyCoreNeoForge.fluids(handler);
    }

    @Override
    public void exposeHeldEnergy(Supplier<? extends Item> item, int capacity, int maxInsert, int maxExtract) {
        capability(event -> event.registerItem(Capabilities.Energy.ITEM, (stack, access) -> new ItemAccessEnergyHandler(
                access, HeldComponents.ENERGY.get(), capacity, maxInsert, maxExtract), item.get()));
    }

    @Override
    public void exposeHeldFluid(Supplier<? extends Item> item, int capacity) {
        capability(event -> event.registerItem(Capabilities.Fluid.ITEM,
                (stack, access) -> new NeoForgeHeldFluid(access, capacity), item.get()));
    }

    @Override
    public void protocolVersion(String namespace, String version) {
        synchronized (VERSIONS) {
            VERSIONS.put(namespace, version);
        }
    }

    @Override
    public void sendToTracking(ServerLevel level, BlockPos pos, CustomPacketPayload payload) {
        PacketDistributor.sendToPlayersTrackingChunk(level, ChunkPos.containing(pos), payload);
    }

    @Override
    public <M extends AbstractContainerMenu, D> Supplier<MenuType<M>> menu(String modId, String name,
            StreamCodec<? super RegistryFriendlyByteBuf, D> codec, BarelyCoreMenu.Factory<M, D> factory) {
        return this.<MenuType<?>, MenuType<M>>register(modId, Registries.MENU, name, id -> IMenuTypeExtension.create(
                (containerId, inventory, buffer) -> factory.create(containerId, inventory, codec.decode(buffer))));
    }

    @Override
    public <D> void openMenu(ServerPlayer player, Component title, StreamCodec<? super RegistryFriendlyByteBuf, D> codec,
            D data, MenuConstructor server) {
        player.openMenu(new DataMenu<>(server, title, codec, data));
    }

    /** A menu that sends data along when it opens. NeoForge asks the provider to write it. */
    private record DataMenu<D>(MenuConstructor server, Component title,
            StreamCodec<? super RegistryFriendlyByteBuf, D> codec, D data) implements MenuProvider {
        @Override
        public Component getDisplayName() {
            return title;
        }

        @Override
        public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
            return server.createMenu(containerId, inventory, player);
        }

        @Override
        public void writeClientSideData(AbstractContainerMenu menu, RegistryFriendlyByteBuf buffer) {
            codec.encode(buffer, data);
        }
    }

    @Override
    public CreativeModeTab.Builder creativeTab() {
        return CreativeModeTab.builder();
    }

    @Override
    public BarelyCoreFluid fluid(String modId, String name, int rgbTint, boolean withBucket) {
        var fluid = NeoForgeFluids.create(this, modId, name, withBucket);
        Identifier bucketId = withBucket ? Identifier.fromNamespaceAndPath(modId, name + "_bucket") : null;
        synchronized (FLUIDS) {
            FLUIDS.add(new Tinted(fluid.source(), fluid.flowing(), rgbTint, bucketId));
        }
        return fluid;
    }

    @Override
    public java.nio.file.Path gameDir() {
        return net.neoforged.fml.loading.FMLPaths.GAMEDIR.get();
    }

    @Override
    public boolean permits(Player player, BlockPos pos, BlockAction action) {
        Level level = player.level();
        var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos),
                Direction.UP, pos, false);
        var hand = InteractionHand.MAIN_HAND;
        net.neoforged.bus.api.Event event = switch (action) {
            case BREAK -> new net.neoforged.neoforge.event.level.block.BreakBlockEvent(level, pos, level.getBlockState(pos), player);
            case PLACE -> new net.neoforged.neoforge.event.level.BlockEvent.EntityPlaceEvent(
                    net.neoforged.neoforge.common.util.BlockSnapshot.create(level.dimension(), level, pos),
                    level.getBlockState(pos.below()), player);
            case USE -> new net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock(player, hand, pos, hit);
        };
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(event);
        return !((net.neoforged.bus.api.ICancellableEvent) event).isCanceled();
    }

    @Override
    public void storagesChanged(BlockEntity entity) {
        if (entity.getLevel() != null) entity.getLevel().invalidateCapabilities(entity.getBlockPos());
    }

    @Override
    public void flammable(Supplier<? extends net.minecraft.world.level.block.Block> block, int igniteOdds, int burnOdds) {
        Flammables.add(block, igniteOdds, burnOdds);
    }
}
