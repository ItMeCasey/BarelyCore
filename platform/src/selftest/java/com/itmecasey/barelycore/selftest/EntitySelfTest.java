package com.itmecasey.barelycore.selftest;

import com.itmecasey.barelycore.api.entity.BarelyCoreEntities;
import com.itmecasey.barelycore.api.loot.BarelyCoreLoot;
import com.itmecasey.barelycore.api.registration.BarelyCoreRegistrations;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.Heightmap;

/** A mob registered through the API, checked once the server is up. */
public final class EntitySelfTest {
    private static Supplier<EntityType<Pig>> type;
    private static Supplier<Item> egg;

    private static BarelyCoreEntities.Data<Integer> data;
    private static int joined;
    private static int bred;
    private static boolean extraDropped;

    private EntitySelfTest() {}

    public static void register() {
        data = BarelyCoreEntities.data("barelycore", "selftest_data", com.mojang.serialization.Codec.INT,
                net.minecraft.network.codec.ByteBufCodecs.VAR_INT.cast());
        BarelyCoreEntities.onJoin(entity -> {
            joined++;
            if (entity instanceof net.minecraft.world.entity.item.ItemEntity item
                    && item.getItem().is(net.minecraft.world.item.Items.EMERALD)) extraDropped = true;
        });
        BarelyCoreEntities.onBred((child, first, second) -> bred++);
        BarelyCoreEntities.onDrops((entity, source, drops) -> entity.getType() != type.get() ? java.util.List.of()
                : java.util.List.of(new net.minecraft.world.entity.item.ItemEntity(entity.level(), entity.getX(), entity.getY(),
                        entity.getZ(), new ItemStack(net.minecraft.world.item.Items.EMERALD))));
        BarelyCoreLoot.addTable(net.minecraft.resources.Identifier.withDefaultNamespace("blocks/dirt"),
                net.minecraft.resources.Identifier.withDefaultNamespace("blocks/oak_planks"));
        type = BarelyCoreRegistrations.<EntityType<?>, EntityType<Pig>>register("barelycore", Registries.ENTITY_TYPE, "selftest_mob",
                id -> EntityType.Builder.<Pig>of(Pig::new, MobCategory.CREATURE).sized(0.9F, 0.9F)
                        .build(ResourceKey.create(Registries.ENTITY_TYPE, id)));
        BarelyCoreEntities.attributes(type, Pig::createAttributes);
        BarelyCoreEntities.spawnPlacement(type, SpawnPlacementTypes.NO_RESTRICTIONS, Heightmap.Types.MOTION_BLOCKING,
                (t, level, reason, pos, random) -> pos.getY() == 12345);
        egg = BarelyCoreEntities.spawnEgg("barelycore", "selftest_mob_spawn_egg", type, 0x336699, 0xffcc00);
    }

    public static void run(ServerLevel level) {
        Pig mob = type.get().create(level, EntitySpawnReason.COMMAND);
        check(mob != null && mob.getMaxHealth() > 0, "a registered mob is created with its attributes");
        check(SpawnPlacements.getPlacementType(type.get()) == SpawnPlacementTypes.NO_RESTRICTIONS, "the spawn placement is registered");
        check(new ItemStack(egg.get()).get(net.minecraft.core.component.DataComponents.ENTITY_DATA).type() == type.get(), "the spawn egg holds the mob's type");
        events(level, mob);
    }

    private static void events(ServerLevel level, Pig mob) {
        check(data.get(mob) == null, "an entity starts without data");
        data.set(mob, 7);
        check(data.get(mob) != null && data.get(mob) == 7, "entity data is stored");

        var at = level.getRespawnData().pos().above(5);
        level.getChunk(at);
        mob.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0.0F, 0.0F);
        int before = joined;
        level.addFreshEntity(mob);
        check(joined > before, "the join listener hears a new entity");

        Pig partner = type.get().create(level, EntitySpawnReason.COMMAND);
        partner.snapTo(mob.getX(), mob.getY(), mob.getZ(), 0.0F, 0.0F);
        mob.spawnChildFromBreeding(level, partner);
        check(bred == 1, "the breeding listener hears a birth");

        mob.kill(level);
        check(extraDropped, "the drops listener adds a drop to the world");

        var table = level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE,
                net.minecraft.resources.Identifier.withDefaultNamespace("blocks/dirt")));
        var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(level)
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN,
                        net.minecraft.world.phys.Vec3.atCenterOf(at))
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.BLOCK_STATE,
                        net.minecraft.world.level.block.Blocks.DIRT.defaultBlockState())
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.TOOL, ItemStack.EMPTY)
                .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.BLOCK);
        check(table.getRandomItems(params).stream().anyMatch(stack -> stack.is(net.minecraft.world.item.Items.OAK_PLANKS)),
                "a loot table gets the added pool");
    }

    private static void check(boolean ok, String what) {
        if (!ok) throw new IllegalStateException("Entity self-test failed: " + what);
        org.slf4j.LoggerFactory.getLogger("barelycore").info("ENTITY SELFTEST PASS: {}", what);
    }
}
