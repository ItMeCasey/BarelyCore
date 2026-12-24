package com.itmecasey.barelycore.forge.platform;

import com.itmecasey.barelycore.api.entity.BarelyCoreEntities;
import com.itmecasey.barelycore.api.network.BarelyCorePayloads;
import com.mojang.serialization.Codec;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.network.PacketDistributor;

/**
 * Entity data on Forge, which has no data attachments: kept in the entity's persistent data, which is saved with it,
 * and sent to the players who see the entity.
 */
final class ForgeEntityData {
    record Sync(int entity, String key, CompoundTag value) implements CustomPacketPayload {
        static final Type<Sync> TYPE = new Type<>(Identifier.fromNamespaceAndPath("barelycore", "entity_data"));
        static final StreamCodec<RegistryFriendlyByteBuf, Sync> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Sync::entity, ByteBufCodecs.STRING_UTF8, Sync::key,
                ByteBufCodecs.TRUSTED_COMPOUND_TAG, Sync::value, Sync::new);

        @Override
        public Type<Sync> type() {
            return TYPE;
        }
    }

    private static final List<String> KEYS = new CopyOnWriteArrayList<>();

    private ForgeEntityData() {}

    static void install() {
        BarelyCorePayloads.playToClient(Sync.TYPE, Sync.CODEC, (payload, player) -> {
            Entity entity = player.level().getEntity(payload.entity());
            if (entity != null) entity.getPersistentData().put(payload.key(), payload.value());
        });
        PlayerEvent.StartTracking.BUS.addListener((PlayerEvent.StartTracking event) -> {
            if (!(event.getEntity() instanceof ServerPlayer player)) return;
            Entity target = event.getTarget();
            for (String key : KEYS) {
                target.getPersistentData().getCompound(key)
                        .ifPresent(value -> BarelyCorePayloads.sendToPlayer(player, new Sync(target.getId(), key, value)));
            }
        });
    }

    static <T> BarelyCoreEntities.Data<T> create(Identifier id, Codec<T> codec) {
        String key = id.toString();
        KEYS.add(key);
        Codec<T> wrapped = codec.fieldOf("value").codec();
        return new BarelyCoreEntities.Data<T>() {
            @Override
            public T get(Entity entity) {
                return entity.getPersistentData().getCompound(key)
                        .flatMap(tag -> wrapped.parse(entity.registryAccess().createSerializationContext(NbtOps.INSTANCE), tag)
                                .result())
                        .orElse(null);
            }

            @Override
            public void set(Entity entity, T value) {
                Tag tag = wrapped.encodeStart(entity.registryAccess().createSerializationContext(NbtOps.INSTANCE), value)
                        .getOrThrow();
                CompoundTag compound = (CompoundTag) tag;
                entity.getPersistentData().put(key, compound);
                if (!entity.level().isClientSide()) {
                    PacketDistributor.TRACKING_ENTITY.with(entity)
                            .send(new net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket(new Sync(entity.getId(), key, compound)));
                }
            }
        };
    }
}
