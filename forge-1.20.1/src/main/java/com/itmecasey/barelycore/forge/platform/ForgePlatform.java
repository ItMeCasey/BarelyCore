package com.itmecasey.barelycore.forge.platform;

import com.itmecasey.barelycore.api.compat.BarelyCoreEnergyStorage;
import com.itmecasey.barelycore.api.compat.BarelyCoreFluidStack;
import com.itmecasey.barelycore.api.compat.BarelyCoreFluidStorage;
import com.itmecasey.barelycore.api.compat.BarelyCoreForge;
import com.itmecasey.barelycore.api.compat.BarelyCoreItemStorage;
import com.itmecasey.barelycore.api.config.BarelyCoreConfigs;
import com.itmecasey.barelycore.api.fluid.BarelyCoreFluid;
import com.itmecasey.barelycore.api.menu.BarelyCoreMenu;
import com.itmecasey.barelycore.api.network.BarelyCorePayload;
import com.itmecasey.barelycore.api.network.PayloadCodec;
import com.itmecasey.barelycore.api.network.PayloadType;
import com.itmecasey.barelycore.api.storage.BarelyCoreBattery;
import com.itmecasey.barelycore.api.storage.BarelyCoreTank;
import com.itmecasey.barelycore.internal.Ids;
import com.itmecasey.barelycore.internal.platform.Platform;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuConstructor;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.javafmlmod.FMLModContainer;
import net.minecraftforge.items.wrapper.InvWrapper;
import net.minecraftforge.items.wrapper.SidedInvWrapper;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import org.slf4j.LoggerFactory;

/** The Forge 26.x side of the BarelyCore API. Mods are constructed in parallel, so shared state is locked. */
public final class ForgePlatform implements Platform {
    private static final java.util.List<java.util.function.Consumer<net.minecraftforge.event.entity.EntityAttributeCreationEvent>> ATTRIBUTES = new java.util.ArrayList<>();
    private static final java.util.List<java.util.function.Consumer<net.minecraftforge.event.entity.SpawnPlacementRegisterEvent>> PLACEMENTS = new java.util.ArrayList<>();

    /** Core's own mod bus listeners: hand over the attributes and spawn placements queued during mod construction. */
    public static void registerEntities(net.minecraftforge.eventbus.api.IEventBus modBus) {
        modBus.addListener((net.minecraftforge.event.entity.EntityAttributeCreationEvent event) -> {
            synchronized (ATTRIBUTES) {
                ATTRIBUTES.forEach(entry -> entry.accept(event));
            }
        });
        modBus.addListener((net.minecraftforge.event.entity.SpawnPlacementRegisterEvent event) -> {
            synchronized (PLACEMENTS) {
                PLACEMENTS.forEach(entry -> entry.accept(event));
            }
        });
    }

    @Override
    public <T extends net.minecraft.world.entity.LivingEntity> void entityAttributes(
            java.util.function.Supplier<? extends net.minecraft.world.entity.EntityType<T>> type,
            java.util.function.Supplier<net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder> attributes) {
        synchronized (ATTRIBUTES) {
            ATTRIBUTES.add(event -> event.put(type.get(), attributes.get().build()));
        }
    }

    @Override
    public <T extends net.minecraft.world.entity.Mob> void spawnPlacement(java.util.function.Supplier<net.minecraft.world.entity.EntityType<T>> type,
            net.minecraft.world.entity.SpawnPlacements.Type placement, net.minecraft.world.level.levelgen.Heightmap.Types heightmap,
            net.minecraft.world.entity.SpawnPlacements.SpawnPredicate<T> rule) {
        synchronized (PLACEMENTS) {
            PLACEMENTS.add(event -> event.register(type.get(), placement, heightmap, rule,
                    net.minecraftforge.event.entity.SpawnPlacementRegisterEvent.Operation.REPLACE));
        }
    }

    @Override
    public net.minecraft.world.item.Item spawnEgg(
            java.util.function.Supplier<? extends net.minecraft.world.entity.EntityType<? extends net.minecraft.world.entity.Mob>> type,
            int baseColor, int spotColor) {
        return new net.minecraftforge.common.ForgeSpawnEggItem(type, baseColor, spotColor, new net.minecraft.world.item.Item.Properties());
    }

    /** A fluid whose client appearance Core registers. */
    record Tinted(Supplier<FlowingFluid> source, Supplier<FlowingFluid> flowing, int tint) {}

    /** One channel: a namespace's payloads, split by whether the other side may lack them. */
    private record ChannelKey(String namespace, boolean optional) {}

    private record Pending<T extends BarelyCorePayload>(boolean toServer, PayloadType<T> type,
            PayloadCodec<T> codec, BiConsumer<T, Player> handler) {}

    private static final Map<String, DeferredRegister<?>> REGISTERS = new HashMap<>();
    private static final Map<ChannelKey, List<Pending<?>>> PAYLOADS = new LinkedHashMap<>();
    private static final Map<PayloadType<?>, SimpleChannel> CHANNELS = new HashMap<>();
    private static final Map<String, String> VERSIONS = new HashMap<>();
    private static final List<Tinted> FLUIDS = new ArrayList<>();

    private record Exposure(Supplier<? extends BlockEntityType<?>> type, ResourceLocation id, Capability<?> capability,
            BiFunction<BlockEntity, Direction, Object> handler) {}

    private static final List<Exposure> EXPOSURES = new ArrayList<>();
    private static int exposureCount;

    /** Types whose items a mod exposes, so the container mixin knows when Core's handler must answer. */
    private static final Map<BlockEntityType<?>, Boolean> ITEM_EXPOSED = new java.util.concurrent.ConcurrentHashMap<>();

    /** True when {@code BarelyCoreStorages.exposeItems} was called for this block entity type. */
    public static boolean exposesItems(BlockEntityType<?> type) {
        return ITEM_EXPOSED.computeIfAbsent(type, key -> {
            synchronized (EXPOSURES) {
                for (Exposure exposure : EXPOSURES) {
                    if (exposure.capability() == ForgeCapabilities.ITEM_HANDLER && exposure.type().get() == key) return true;
                }
                return false;
            }
        });
    }

    /** Offers every exposed block entity storage through Forge's capabilities. */
    public static void install() {
        MinecraftForge.EVENT_BUS.addGenericListener(BlockEntity.class, ForgePlatform::attach);
    }

    private static void attach(AttachCapabilitiesEvent<BlockEntity> event) {
        BlockEntity entity = event.getObject();
        synchronized (EXPOSURES) {
            for (Exposure exposure : EXPOSURES) {
                if (entity.getType() == exposure.type().get()) {
                    var made = new HashMap<Object, LazyOptional<Object>>();
                    event.addCapability(exposure.id(), provider(entity, exposure, made));
                    event.addListener(() -> {
                        var gone = List.copyOf(made.values());
                        made.clear();
                        gone.forEach(LazyOptional::invalidate);
                    });
                }
            }
        }
    }

    private static ICapabilityProvider provider(BlockEntity entity, Exposure exposure,
            Map<Object, LazyOptional<Object>> made) {
        return new ICapabilityProvider() {
            @Override
            @SuppressWarnings("unchecked")
            public <C> LazyOptional<C> getCapability(Capability<C> capability, Direction side) {
                if (capability != exposure.capability()) return LazyOptional.empty();
                Object handler = exposure.handler().apply(entity, side);
                if (handler == null) return LazyOptional.empty();
                return (LazyOptional<C>) made.computeIfAbsent(handler, key -> LazyOptional.of(() -> key));
            }
        };
    }

    private static <T extends BlockEntity> void expose(Supplier<? extends BlockEntityType<T>> type, String kind,
            Capability<?> capability, BiFunction<T, Direction, Object> handler) {
        ITEM_EXPOSED.clear();
        synchronized (EXPOSURES) {
            @SuppressWarnings("unchecked")
            BiFunction<BlockEntity, Direction, Object> erased = (entity, side) -> handler.apply((T) entity, side);
            EXPOSURES.add(new Exposure(type, Ids.of("barelycore", kind + "_" + exposureCount++),
                    capability, erased));
        }
    }

    static List<Tinted> fluidsToDraw() {
        synchronized (FLUIDS) {
            return List.copyOf(FLUIDS);
        }
    }

    /** Builds one channel per mod once every mod has added its payloads. */
    public static void buildChannels() {
        synchronized (PAYLOADS) {
            PAYLOADS.forEach(ForgePlatform::build);
        }
    }

    /** One message on the wire: which payload, and the bytes its codec wrote. */
    private record Envelope(ResourceLocation id, BarelyCorePayload payload) {}

    private static void build(ChannelKey key, List<Pending<?>> payloads) {
        String version = VERSIONS.getOrDefault(key.namespace(), "1");
        java.util.function.Predicate<String> accepts = key.optional()
                ? NetworkRegistry.acceptMissingOr(version) : version::equals;
        SimpleChannel channel = NetworkRegistry.newSimpleChannel(
                Ids.of(key.namespace(), key.optional() ? "barelycore_optional" : "barelycore"),
                () -> version, accepts, accepts);
        Map<ResourceLocation, Pending<?>> byId = new HashMap<>();
        payloads.forEach(payload -> byId.put(payload.type().id(), payload));
        channel.registerMessage(0, Envelope.class,
                (envelope, buffer) -> {
                    buffer.writeResourceLocation(envelope.id());
                    encode(byId.get(envelope.id()), envelope.payload(), buffer);
                },
                buffer -> {
                    ResourceLocation id = buffer.readResourceLocation();
                    return new Envelope(id, byId.get(id).codec().decode(buffer));
                },
                (envelope, context) -> {
                    var network = context.get();
                    network.enqueueWork(() -> {
                        Player player = network.getSender() != null ? network.getSender() : ForgeClientPlayer.get();
                        try {
                            handle(byId.get(envelope.id()), envelope.payload(), player);
                        } catch (RuntimeException problem) {
                            LoggerFactory.getLogger("barelycore").error("Payload handler for {} failed", envelope.id(), problem);
                            throw problem;
                        }
                    });
                    network.setPacketHandled(true);
                });
        payloads.forEach(payload -> CHANNELS.put(payload.type(), channel));
    }

    @SuppressWarnings("unchecked")
    private static <T extends BarelyCorePayload> void encode(Pending<T> pending, BarelyCorePayload payload, FriendlyByteBuf buffer) {
        pending.codec().encode(buffer, (T) payload);
    }

    @SuppressWarnings("unchecked")
    private static <T extends BarelyCorePayload> void handle(Pending<T> pending, BarelyCorePayload payload, Player player) {
        pending.handler().accept((T) payload, player);
    }

    @SuppressWarnings("unchecked")
    private static <T extends BarelyCorePayload> void queue(boolean toServer, boolean optional, PayloadType<T> type,
            PayloadCodec<T> codec, BiConsumer<T, Player> handler) {
        synchronized (PAYLOADS) {
            PAYLOADS.computeIfAbsent(new ChannelKey(type.id().getNamespace(), optional), key -> new ArrayList<>())
                    .add(new Pending<>(toServer, type, codec, handler));
        }
    }

    private static SimpleChannel channel(BarelyCorePayload payload) {
        synchronized (PAYLOADS) {
            var channel = CHANNELS.get(payload.type());
            if (channel == null) throw new IllegalStateException("Unregistered payload " + payload.type().id());
            return channel;
        }
    }

    private static ModContainer container(String modId) {
        return ModList.get().getModContainerById(modId)
                .orElseThrow(() -> new IllegalArgumentException("No loaded mod with ID " + modId));
    }

    @Override
    public boolean isModLoaded(String modId) {
        return ModList.get().isLoaded(modId);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T, I extends T> Supplier<I> register(String modId, ResourceKey<? extends Registry<T>> registry, String name,
            Function<ResourceLocation, ? extends I> factory) {
        synchronized (REGISTERS) {
            var deferred = (DeferredRegister<T>) REGISTERS.computeIfAbsent(registry.location() + "|" + modId, key -> {
                DeferredRegister<T> created = DeferredRegister.create(registry, modId);
                created.register(((FMLModContainer) container(modId)).getEventBus());
                return created;
            });
            return deferred.register(name, () -> factory.apply(Ids.of(modId, name)));
        }
    }

    @Override
    public <T extends BlockEntity> BlockEntityType<T> blockEntityType(
            BiFunction<BlockPos, BlockState, ? extends T> factory, Set<Block> blocks) {
        return BlockEntityType.Builder.<T>of(factory::apply, blocks.toArray(Block[]::new)).build(null);
    }

    @Override
    public BarelyCoreConfigs.Builder config(String modId, BarelyCoreConfigs.Side side, String fileName) {
        return new ForgeConfigBuilder((FMLModContainer) container(modId), side, fileName);
    }

    @Override
    public <T extends BarelyCorePayload> void playToServer(PayloadType<T> type,
            PayloadCodec<T> codec, BiConsumer<T, ServerPlayer> handler) {
        queue(true, false, type, codec, (payload, player) -> handler.accept(payload, (ServerPlayer) player));
    }

    @Override
    public <T extends BarelyCorePayload> void playToClient(PayloadType<T> type,
            PayloadCodec<T> codec, BiConsumer<T, Player> handler, boolean optional) {
        queue(false, optional, type, codec, handler);
    }

    @Override
    public void sendToServer(BarelyCorePayload payload) {
        channel(payload).sendToServer(new Envelope(payload.type().id(), payload));
    }

    @Override
    public void sendToPlayer(ServerPlayer player, BarelyCorePayload payload) {
        channel(payload).send(PacketDistributor.PLAYER.with(() -> player), new Envelope(payload.type().id(), payload));
    }

    @Override
    public void sendToTracking(ServerLevel level, BlockPos pos, BarelyCorePayload payload) {
        channel(payload).send(PacketDistributor.TRACKING_CHUNK.with(() -> level.getChunkAt(pos)), new Envelope(payload.type().id(), payload));
    }

    @Override
    public void protocolVersion(String namespace, String version) {
        synchronized (PAYLOADS) {
            VERSIONS.put(namespace, version);
        }
    }

    @Override
    public BarelyCoreItemStorage items(Level level, BlockPos pos, Direction side) {
        BlockEntity entity = level.getBlockEntity(pos);
        if (entity == null) return null;
        var handler = entity.getCapability(ForgeCapabilities.ITEM_HANDLER, side).orElse(null);
        return handler == null ? null : BarelyCoreForge.items(handler);
    }

    @Override
    public BarelyCoreFluidStorage fluids(Level level, BlockPos pos, Direction side) {
        BlockEntity entity = level.getBlockEntity(pos);
        if (entity == null) return null;
        var handler = entity.getCapability(ForgeCapabilities.FLUID_HANDLER, side).orElse(null);
        return handler == null ? null : BarelyCoreForge.fluids(handler);
    }

    @Override
    public BarelyCoreEnergyStorage energy(Level level, BlockPos pos, Direction side) {
        BlockEntity entity = level.getBlockEntity(pos);
        if (entity == null) return null;
        var handler = entity.getCapability(ForgeCapabilities.ENERGY, side).orElse(null);
        return handler == null ? null : BarelyCoreForge.energy(handler);
    }

    @Override
    public <T extends BlockEntity> void exposeItems(Supplier<? extends BlockEntityType<T>> type,
            BiFunction<? super T, Direction, ? extends Container> storage) {
        Map<Object, Object> wrappers = new java.util.WeakHashMap<>();
        expose(type, "items", ForgeCapabilities.ITEM_HANDLER, (entity, side) -> {
            Container container = storage.apply(entity, side);
            if (container == null) return null;
            if (container instanceof WorldlyContainer sided && side != null) return new SidedInvWrapper(sided, side);
            synchronized (wrappers) {
                return wrappers.computeIfAbsent(container, key -> new InvWrapper((Container) key));
            }
        });
    }

    @Override
    public <T extends BlockEntity> void exposeFluids(Supplier<? extends BlockEntityType<T>> type,
            BiFunction<? super T, Direction, BarelyCoreTank> storage) {
        expose(type, "fluids", ForgeCapabilities.FLUID_HANDLER, (entity, side) -> {
            BarelyCoreTank tank = storage.apply(entity, side);
            return tank == null ? null : tank.view(ForgeStorageViews.Tank::new);
        });
    }

    @Override
    public <T extends BlockEntity> void exposeEnergy(Supplier<? extends BlockEntityType<T>> type,
            BiFunction<? super T, Direction, BarelyCoreBattery> storage) {
        expose(type, "energy", ForgeCapabilities.ENERGY, (entity, side) -> {
            BarelyCoreBattery battery = storage.apply(entity, side);
            return battery == null ? null : battery.view(ForgeStorageViews.Battery::new);
        });
    }

    @Override
    public BarelyCoreEnergyStorage heldEnergy(Player player, InteractionHand hand) {
        var handler = player.getItemInHand(hand).getCapability(ForgeCapabilities.ENERGY, null).orElse(null);
        return handler == null ? null : BarelyCoreForge.energy(handler);
    }

    @Override
    public BarelyCoreFluidStorage heldFluids(Player player, InteractionHand hand) {
        ItemStack initial = player.getItemInHand(hand);
        if (initial.isEmpty()) return null;
        if (initial.copyWithCount(1).getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM, null).orElse(null) == null) {
            return null;
        }
        return new BarelyCoreFluidStorage() {
            private IFluidHandlerItem currentHandler() {
                ItemStack held = player.getItemInHand(hand);
                if (held.isEmpty()) return null;
                return held.copyWithCount(1).getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM, null).orElse(null);
            }

            @Override
            public int size() {
                var handler = currentHandler();
                return handler == null ? 0 : handler.getTanks();
            }

            @Override
            public int capacity(int tank) {
                var handler = currentHandler();
                return handler == null ? -1 : handler.getTankCapacity(tank);
            }

            @Override
            public BarelyCoreFluidStack getStack(int tank) {
                var handler = currentHandler();
                return handler == null ? BarelyCoreFluidStack.EMPTY : BarelyCoreForge.fromForge(handler.getFluidInTank(tank));
            }

            @Override
            public int insert(BarelyCoreFluidStack stack, boolean simulate) {
                Objects.requireNonNull(stack, "stack");
                if (stack.isEmpty()) return 0;
                ItemStack held = player.getItemInHand(hand);
                if (held.isEmpty()) return 0;
                var handler = held.copyWithCount(1).getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM, null).orElse(null);
                if (handler == null) return 0;
                int filled = handler.fill(BarelyCoreForge.toForge(stack),
                        simulate ? IFluidHandler.FluidAction.SIMULATE : IFluidHandler.FluidAction.EXECUTE);
                if (!simulate && filled > 0) {
                    player.setItemInHand(hand, ItemUtils.createFilledResult(held, player, handler.getContainer()));
                }
                return filled;
            }

            @Override
            public BarelyCoreFluidStack extract(int tank, int amount, boolean simulate) {
                if (amount <= 0) return BarelyCoreFluidStack.EMPTY;
                ItemStack held = player.getItemInHand(hand);
                if (held.isEmpty()) return BarelyCoreFluidStack.EMPTY;
                var handler = held.copyWithCount(1).getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM, null).orElse(null);
                if (handler == null) return BarelyCoreFluidStack.EMPTY;
                FluidStack inTank = handler.getFluidInTank(tank);
                if (inTank.isEmpty()) return BarelyCoreFluidStack.EMPTY;
                FluidStack drained = handler.drain(new FluidStack(inTank, amount),
                        simulate ? IFluidHandler.FluidAction.SIMULATE : IFluidHandler.FluidAction.EXECUTE);
                if (!simulate && !drained.isEmpty()) {
                    player.setItemInHand(hand, ItemUtils.createFilledResult(held, player, handler.getContainer()));
                }
                return BarelyCoreForge.fromForge(drained);
            }
        };
    }

    @Override
    public void exposeHeldEnergy(Supplier<? extends Item> item, int capacity, int maxInsert, int maxExtract) {
        ForgeHeld.energy(item, capacity, maxInsert, maxExtract);
    }

    @Override
    public void exposeHeldFluid(Supplier<? extends Item> item, int capacity) {
        ForgeHeld.fluid(item, capacity);
    }

    @Override
    public <M extends AbstractContainerMenu, D> Supplier<MenuType<M>> menu(String modId, String name,
            PayloadCodec<D> codec, BarelyCoreMenu.Factory<M, D> factory) {
        return this.<MenuType<?>, MenuType<M>>register(modId, Registries.MENU, name, id -> IForgeMenuType.create(
                (containerId, inventory, buffer) -> factory.create(containerId, inventory, codec.decode(buffer))));
    }

    @Override
    public <D> void openMenu(ServerPlayer player, Component title, PayloadCodec<D> codec, D data, MenuConstructor server) {
        NetworkHooks.openScreen(player, new SimpleMenuProvider(server, title), buffer -> codec.encode(buffer, data));
    }

    @Override
    public CreativeModeTab.Builder creativeTab() {
        return CreativeModeTab.builder();
    }

    @Override
    public BarelyCoreFluid fluid(String modId, String name, int rgbTint, boolean withBucket) {
        var fluid = ForgeFluids.create(this, modId, name, rgbTint, withBucket);
        synchronized (FLUIDS) {
            FLUIDS.add(new Tinted(fluid.source(), fluid.flowing(), rgbTint));
        }
        return fluid;
    }

    @Override
    public java.nio.file.Path gameDir() {
        return net.minecraftforge.fml.loading.FMLPaths.GAMEDIR.get();
    }

    @Override
    public boolean permits(Player player, BlockPos pos, BlockAction action) {
        Level level = player.level();
        var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos),
                Direction.UP, pos, false);
        var hand = InteractionHand.MAIN_HAND;
        net.minecraftforge.eventbus.api.Event event = switch (action) {
            case BREAK -> new net.minecraftforge.event.level.BlockEvent.BreakEvent(level, pos, level.getBlockState(pos), player);
            case PLACE -> new net.minecraftforge.event.level.BlockEvent.EntityPlaceEvent(
                    net.minecraftforge.common.util.BlockSnapshot.create(level.dimension(), level, pos),
                    level.getBlockState(pos.below()), player);
            case USE -> new net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock(player, hand, pos, hit);
        };
        return !net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(event);
    }

    @Override
    public <T extends BlockEntity> void exposeFluidStorage(Supplier<? extends BlockEntityType<T>> type,
            BiFunction<? super T, Direction, ? extends BarelyCoreFluidStorage> storage) {
        Map<BarelyCoreFluidStorage, IFluidHandler> views = new WeakHashMap<>();
        expose(type, "fluids", ForgeCapabilities.FLUID_HANDLER, (entity, side) -> {
            BarelyCoreFluidStorage found = storage.apply(entity, side);
            if (found == null) return null;
            if (found instanceof BarelyCoreTank tank) return tank.view(ForgeStorageViews.Tank::new);
            synchronized (views) {
                return views.computeIfAbsent(found, ForgeStorageViews.FluidStorage::new);
            }
        });
    }

    @Override
    public <T extends BlockEntity> void exposeEnergyStorage(Supplier<? extends BlockEntityType<T>> type,
            BiFunction<? super T, Direction, ? extends BarelyCoreEnergyStorage> storage) {
        Map<BarelyCoreEnergyStorage, IEnergyStorage> views = new WeakHashMap<>();
        expose(type, "energy", ForgeCapabilities.ENERGY, (entity, side) -> {
            BarelyCoreEnergyStorage found = storage.apply(entity, side);
            if (found == null) return null;
            if (found instanceof BarelyCoreBattery battery) return battery.view(ForgeStorageViews.Battery::new);
            synchronized (views) {
                return views.computeIfAbsent(found, ForgeStorageViews.EnergyStorageView::new);
            }
        });
    }

    @Override
    public void storagesChanged(BlockEntity entity) {
        entity.invalidateCaps();
        entity.reviveCaps();
    }

    @Override
    public BarelyCoreFluidStorage itemFluids(ItemStack stack) {
        var handler = stack.copy().getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM, null).orElse(null);
        return handler == null ? null : BarelyCoreForge.fluids(handler);
    }

    @Override
    public void flammable(Supplier<? extends net.minecraft.world.level.block.Block> block, int igniteOdds, int burnOdds) {
        Flammables.add(block, igniteOdds, burnOdds);
    }
}
