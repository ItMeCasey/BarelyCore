package com.itmecasey.barelycore.fabric.mixin;

import com.itmecasey.barelycore.internal.EntityHooks;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.animal.Animal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Animal.class)
public abstract class BreedingMixin {
    @Inject(method = "finalizeSpawnChildFromBreeding", at = @At("HEAD"))
    private void barelycore$bred(ServerLevel level, Animal partner, AgeableMob child, CallbackInfo info) {
        EntityHooks.bred(child, (Animal) (Object) this, partner);
    }
}
