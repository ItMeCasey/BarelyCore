package com.itmecasey.barelycore.internal;

import com.itmecasey.barelycore.api.entity.BarelyCoreEntities;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;

/** The entity listeners of every mod; each loader's events call these. */
public final class EntityHooks {
    public static final List<Consumer<Entity>> JOIN = new CopyOnWriteArrayList<>();
    public static final List<BarelyCoreEntities.Interaction> INTERACT = new CopyOnWriteArrayList<>();
    public static final List<BarelyCoreEntities.Breeding> BRED = new CopyOnWriteArrayList<>();
    public static final List<BarelyCoreEntities.Drops> DROPS = new CopyOnWriteArrayList<>();

    private EntityHooks() {}

    public static void join(Entity entity) {
        if (!entity.level().isClientSide()) JOIN.forEach(listener -> listener.accept(entity));
    }

    /** True when a mod handled the click. */
    public static boolean interact(Player player, InteractionHand hand, Entity target) {
        for (BarelyCoreEntities.Interaction listener : INTERACT) {
            if (listener.interact(player, hand, target)) return true;
        }
        return false;
    }

    public static void bred(AgeableMob child, Mob first, Mob second) {
        BRED.forEach(listener -> listener.bred(child, first, second));
    }

    /** The further drops; listeners may also change the stacks already there. */
    public static List<ItemEntity> drops(LivingEntity entity, DamageSource source, Collection<ItemEntity> drops) {
        List<ItemEntity> added = new ArrayList<>();
        DROPS.forEach(listener -> added.addAll(listener.drops(entity, source, drops)));
        return added;
    }
}
