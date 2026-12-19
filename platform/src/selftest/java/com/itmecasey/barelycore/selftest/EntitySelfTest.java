package com.itmecasey.barelycore.selftest;

import com.itmecasey.barelycore.api.entity.BarelyCoreEntities;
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

    private EntitySelfTest() {}

    public static void register() {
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
    }

    private static void check(boolean ok, String what) {
        if (!ok) throw new IllegalStateException("Entity self-test failed: " + what);
        org.slf4j.LoggerFactory.getLogger("barelycore").info("ENTITY SELFTEST PASS: {}", what);
    }
}
