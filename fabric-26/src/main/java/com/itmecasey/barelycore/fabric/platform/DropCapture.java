package com.itmecasey.barelycore.fabric.platform;

import com.itmecasey.barelycore.internal.EntityHooks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;

/** Holds back the items a dying entity drops until the drop listeners have seen them; used by Core's mixins. */
public final class DropCapture {
    private static final ThreadLocal<List<ItemEntity>> CAPTURED = new ThreadLocal<>();

    private DropCapture() {}

    public static void begin(LivingEntity entity) {
        if (!EntityHooks.DROPS.isEmpty() && !entity.level().isClientSide() && CAPTURED.get() == null) {
            CAPTURED.set(new ArrayList<>());
        }
    }

    /** True when the entity is a drop that is being held back. */
    public static boolean capture(Object entity) {
        List<ItemEntity> captured = CAPTURED.get();
        if (captured == null || !(entity instanceof ItemEntity item)) return false;
        captured.add(item);
        return true;
    }

    public static void end(LivingEntity entity, DamageSource source) {
        List<ItemEntity> captured = CAPTURED.get();
        if (captured == null) return;
        CAPTURED.remove();
        captured.addAll(EntityHooks.drops(entity, source, captured));
        captured.forEach(entity.level()::addFreshEntity);
    }
}
