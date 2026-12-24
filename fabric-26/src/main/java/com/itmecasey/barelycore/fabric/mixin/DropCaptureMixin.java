package com.itmecasey.barelycore.fabric.mixin;

import com.itmecasey.barelycore.fabric.platform.DropCapture;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerLevel.class)
public abstract class DropCaptureMixin {
    @Inject(method = "addFreshEntity", at = @At("HEAD"), cancellable = true)
    private void barelycore$capture(Entity entity, CallbackInfoReturnable<Boolean> info) {
        if (DropCapture.capture(entity)) info.setReturnValue(true);
    }
}
