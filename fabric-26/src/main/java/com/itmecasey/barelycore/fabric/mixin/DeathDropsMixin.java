package com.itmecasey.barelycore.fabric.mixin;

import com.itmecasey.barelycore.fabric.platform.DropCapture;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class DeathDropsMixin {
    @Inject(method = "dropAllDeathLoot", at = @At("HEAD"))
    private void barelycore$dropsStart(ServerLevel level, DamageSource source, CallbackInfo info) {
        DropCapture.begin((LivingEntity) (Object) this);
    }

    @Inject(method = "dropAllDeathLoot", at = @At("RETURN"))
    private void barelycore$dropsEnd(ServerLevel level, DamageSource source, CallbackInfo info) {
        DropCapture.end((LivingEntity) (Object) this, source);
    }
}
