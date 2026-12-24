package com.itmecasey.barelycore.forge.platform;

import com.itmecasey.barelycore.api.compat.BarelyCoreEnergyStorage;
import com.itmecasey.barelycore.api.compat.BarelyCoreFluidStack;
import com.itmecasey.barelycore.api.compat.BarelyCoreFluidStorage;
import com.itmecasey.barelycore.api.compat.BarelyCoreForge;
import com.itmecasey.barelycore.api.compat.BarelyCoreItemStorage;
import com.itmecasey.barelycore.api.config.BarelyCoreConfigs;
import com.itmecasey.barelycore.api.fluid.BarelyCoreFluid;
import com.itmecasey.barelycore.api.menu.BarelyCoreMenu;
import com.itmecasey.barelycore.api.storage.BarelyCoreBattery;
import com.itmecasey.barelycore.api.storage.BarelyCoreTank;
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
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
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
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.javafmlmod.FMLModContainer;
import net.minecraftforge.items.wrapper.InvWrapper;
import net.minecraftforge.items.wrapper.SidedInvWrapper;
import net.minecraftforge.network.Channel;
import org.slf4j.LoggerFactory;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.payload.PayloadFlow;
import net.minecraftforge.network.payload.PayloadProtocol;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

/** The Forge 26.x side of the BarelyCore API. Mods are constructed in parallel, so shared state is locked. */
public final class ForgePlatform implements Platform {
    /** A fluid whose client appearance Core registers. */
    record Tinted(Supplier<FlowingFluid> source, Supplier<FlowingFluid> flowing, int tint, Identifier bucketId) {}

    /** One channel: a namespace's payloads, split by whether the other side may lack them. */
    private record ChannelKey(String namespace, boolean optional) {}

    private interface Registration {
        PayloadFlow<RegistryFriendlyByteBuf, CustomPacketPayload> add(
                PayloadProtocol<RegistryFriendlyByteBuf, CustomPacketPayload> protocol);
    }

    private record Pending<T extends CustomPacketPayload>(boolean toServer, CustomPacketPayload.Type<T> type,
            StreamCodec<RegistryFriendlyByteBuf, T> codec, BiConsumer<T, Player> handler) {}

    private static final Map<String, DeferredRegister<?>> REGISTERS = new HashMap<>();
    private static final Map<ChannelKey, List<Pending<?>>> PAYLOADS = new LinkedHashMap<>();
    private static final Map<CustomPacketPayload.Type<?>, Channel<CustomPacketPayload>> CHANNELS = new HashMap<>();
    private static final Map<String, String> VERSIONS = new HashMap<>();
    private static final List<Tinted> FLUIDS = new ArrayList<>();

    private record Exposure(Supplier<? extends BlockEntityType<?>> type, Identifier id, Capability<?> capability,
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

    private static final List<Consumer<net.minecraftforge.event.entity.EntityAttributeCreationEvent>> ATTRIBUTES = new ArrayList<>();
    private static final List<Consumer<net.minecraftforge.event.entity.SpawnPlacementRegisterEvent>> PLACEMENTS = new ArrayList<>();

    @Override
    public <T> com.itmecasey.barelycore.api.entity.BarelyCoreEntities.Data<T> entityData(String modId, String name,
            com.mojang.serialization.Codec<T> codec, StreamCodec<? super RegistryFriendlyByteBuf, T> sync) {
        return ForgeEntityData.create(Identifier.fromNamespaceAndPath(modId, name), codec);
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
                    net.minecraftforge.event.entity.SpawnPlacementRegisterEvent.Operation.REPLACE));
        }
    }

    /** Offers every exposed block entity storage through Forge's capabilities, and hands over mobs' attributes and spawn placements. */
    public static void install() {
        net.minecraftforge.event.entity.EntityAttributeCreationEvent.BUS.addListener(
                (net.minecraftforge.event.entity.EntityAttributeCreationEvent event) -> {
                    synchronized (ATTRIBUTES) {
                        ATTRIBUTES.forEach(entry -> entry.accept(event));
                    }
                });
        net.minecraftforge.event.entity.SpawnPlacementRegisterEvent.BUS.addListener(
                (net.minecraftforge.event.entity.SpawnPlacementRegisterEvent event) -> {
                    synchronized (PLACEMENTS) {
                        PLACEMENTS.forEach(entry -> entry.accept(event));
                    }
                });
        AttachCapabilitiesEvent.BlockEntities.BUS.addListener(ForgePlatform::attach);
    }

    private static void attach(AttachCapabilitiesEvent.BlockEntities event) {
        BlockEntity entity = event.getObject() instanceof BlockEntity found ? found : null;
        if (entity == null) return;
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
            EXPOSURES.add(new Exposure(type, Identifier.fromNamespaceAndPath("barelycore", kind + "_" + exposureCount++),
                    capability, erased));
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

    /** Builds the channels once every mod has added its payloads. */
    public static void buildChannels() {
        synchronized (PAYLOADS) {
            PAYLOADS.forEach(ForgePlatform::build);
        }
    }

    private static void build(ChannelKey key, List<Pending<?>> payloads) {
        String version = VERSIONS.getOrDefault(key.namespace(), "1");
        var builder = ChannelBuilder.named(Identifier.fromNamespaceAndPath(key.namespace(),
                        key.optional() ? "barelycore_optional" : "barelycore"))
                .networkProtocolVersion(version.matches("\\d{1,9}") ? Integer.parseInt(version) : version.hashCode());
        if (key.optional()) builder = builder.optional();
        var protocol = builder.payloadChannel().play();
        PayloadFlow<RegistryFriendlyByteBuf, CustomPacketPayload> flow = null;
        for (boolean toServer : new boolean[] {false, true}) {
            List<Pending<?>> matching = payloads.stream().filter(payload -> payload.toServer() == toServer).toList();
            if (matching.isEmpty()) continue;
            if (flow == null) flow = toServer ? protocol.serverbound() : protocol.clientbound();
            else flow = toServer ? flow.serverbound() : flow.clientbound();
            for (Pending<?> payload : matching) flow = add(flow, payload);
        }
        if (flow == null) return;
        Channel<CustomPacketPayload> channel = flow.build();
        payloads.forEach(payload -> CHANNELS.put(payload.type(), channel));
    }

    private static <T extends CustomPacketPayload> PayloadFlow<RegistryFriendlyByteBuf, CustomPacketPayload> add(
            PayloadFlow<RegistryFriendlyByteBuf, CustomPacketPayload> flow, Pending<T> payload) {
        return flow.addMain(payload.type(), payload.codec(), (message, context) -> {
            Player player = context.getSender() != null ? context.getSender() : ForgeClientPlayer.get();
            try {
                payload.handler().accept(message, player);
            } catch (RuntimeException problem) {
                // Forge drops what a handler throws, so say it here.
                LoggerFactory.getLogger("barelycore").error("Payload handler for {} failed", payload.type().id(), problem);
                throw problem;
            }
            context.setPacketHandled(true);
        });
    }

    @SuppressWarnings("unchecked")
    private static <T extends CustomPacketPayload> void queue(boolean toServer, boolean optional,
            CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
            BiConsumer<T, Player> handler) {
        synchronized (PAYLOADS) {
            PAYLOADS.computeIfAbsent(new ChannelKey(type.id().getNamespace(), optional), key -> new ArrayList<>())
                    .add(new Pending<>(toServer, type, (StreamCodec<RegistryFriendlyByteBuf, T>) codec, handler));
        }
    }

    private static Channel<CustomPacketPayload> channel(CustomPacketPayload payload) {
        synchronized (PAYLOADS) {
            var channel = CHANNELS.get(payload.type());
            if (channel == null) throw new IllegalStateException("Unregistered payload " + payload.type().id());
            return channel;
        }
    }

    private static ModContainer container(String modId) {
        return ModList.getModContainerById(modId)
                .orElseThrow(() -> new IllegalArgumentException("No loaded mod with ID " + modId));
    }

    @Override
    public boolean isModLoaded(String modId) {
        return ModList.isLoaded(modId);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T, I extends T> Supplier<I> register(String modId, ResourceKey<? extends Registry<T>> registry, String name,
            Function<Identifier, ? extends I> factory) {
        synchronized (REGISTERS) {
            var deferred = (DeferredRegister<T>) REGISTERS.computeIfAbsent(registry.identifier() + "|" + modId, key -> {
                DeferredRegister<T> created = DeferredRegister.create(registry, modId);
                created.register(((FMLModContainer) container(modId)).getModBusGroup());
                return created;
            });
            return deferred.register(name, () -> factory.apply(Identifier.fromNamespaceAndPath(modId, name)));
        }
    }

    @Override
    public <T extends BlockEntity> BlockEntityType<T> blockEntityType(
            BiFunction<BlockPos, BlockState, ? extends T> factory, Set<Block> blocks) {
        return new BlockEntityType<>(factory::apply, blocks);
    }

    @Override
    public BarelyCoreConfigs.Builder config(String modId, BarelyCoreConfigs.Side side, String fileName) {
        return new ForgeConfigBuilder((FMLModContainer) container(modId), side, fileName);
    }

    @Override
    public <T extends CustomPacketPayload> void playToServer(CustomPacketPayload.Type<T> type,
            StreamCodec<? super RegistryFriendlyByteBuf, T> codec, BiConsumer<T, ServerPlayer> handler) {
        queue(true, false, type, codec, (payload, player) -> handler.accept(payload, (ServerPlayer) player));
    }

    @Override
    public <T extends CustomPacketPayload> void playToClient(CustomPacketPayload.Type<T> type,
            StreamCodec<? super RegistryFriendlyByteBuf, T> codec, BiConsumer<T, Player> handler, boolean optional) {
        queue(false, optional, type, codec, handler);
    }

    @Override
    public void sendToServer(CustomPacketPayload payload) {
        channel(payload).send(payload, PacketDistributor.SERVER.noArg());
    }

    @Override
    public void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
        channel(payload).send(payload, PacketDistributor.PLAYER.with(player));
    }

    @Override
    public void sendToTracking(ServerLevel level, BlockPos pos, CustomPacketPayload payload) {
        channel(payload).send(payload, PacketDistributor.TRACKING_CHUNK.with(level.getChunkAt(pos)));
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
            if (container instanceof WorldlyContainer sided && side != null) return LimitedInventories.of(sided, side);
            synchronized (wrappers) {
                return wrappers.computeIfAbsent(container, key -> LimitedInventories.of((Container) key));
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
    public BarelyCoreFluidStorage itemFluids(ItemStack stack) {
        var handler = stack.copy().getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM, null).orElse(null);
        return handler == null ? null : BarelyCoreForge.fluids(handler);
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
            StreamCodec<? super RegistryFriendlyByteBuf, D> codec, BarelyCoreMenu.Factory<M, D> factory) {
        return this.<MenuType<?>, MenuType<M>>register(modId, Registries.MENU, name, id -> IForgeMenuType.create(
                (containerId, inventory, buffer) -> factory.create(containerId, inventory,
                        // Forge hands over a plain buffer; codecs need one that knows the registries.
                        codec.decode(new RegistryFriendlyByteBuf(buffer, inventory.player.registryAccess())))));
    }

    @Override
    public <D> void openMenu(ServerPlayer player, Component title, StreamCodec<? super RegistryFriendlyByteBuf, D> codec,
            D data, MenuConstructor server) {
        player.openMenu(new SimpleMenuProvider(server, title),
                buffer -> codec.encode(new RegistryFriendlyByteBuf(buffer, player.registryAccess()), data));
    }

    @Override
    public CreativeModeTab.Builder creativeTab() {
        return CreativeModeTab.builder();
    }

    @Override
    public BarelyCoreFluid fluid(String modId, String name, int rgbTint, boolean withBucket) {
        var fluid = ForgeFluids.create(this, modId, name, withBucket);
        Identifier bucketId = withBucket ? Identifier.fromNamespaceAndPath(modId, name + "_bucket") : null;
        synchronized (FLUIDS) {
            FLUIDS.add(new Tinted(fluid.source(), fluid.flowing(), rgbTint, bucketId));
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
        return switch (action) {
            case BREAK -> {
                var event = new net.minecraftforge.event.level.BlockEvent.BreakEvent(level, pos, level.getBlockState(pos), player,
                        net.minecraftforge.common.util.Result.DEFAULT);
                boolean cancelled = net.minecraftforge.event.level.BlockEvent.BreakEvent.BUS.post(event);
                yield !cancelled && !event.getResult().isDenied();
            }
            case PLACE -> !net.minecraftforge.event.level.BlockEvent.EntityPlaceEvent.BUS.post(
                    new net.minecraftforge.event.level.BlockEvent.EntityPlaceEvent(
                            net.minecraftforge.common.util.BlockSnapshot.create(level.dimension(), level, pos),
                            level.getBlockState(pos.below()), player));
            case USE -> !net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock.BUS.post(
                    new net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock(player, hand, pos, hit));
        };
    }

    @Override
    public void storagesChanged(BlockEntity entity) {
        entity.invalidateCaps();
        entity.reviveCaps();
    }

    @Override
    public void flammable(Supplier<? extends net.minecraft.world.level.block.Block> block, int igniteOdds, int burnOdds) {
        Flammables.add(block, igniteOdds, burnOdds);
    }
}
