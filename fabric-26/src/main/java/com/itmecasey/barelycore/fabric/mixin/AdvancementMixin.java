package com.itmecasey.barelycore.fabric.mixin;

import com.itmecasey.barelycore.internal.Events;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Fabric has no advancement event, so Core's is raised where the finished advancement's rewards are given. */
@Mixin(PlayerAdvancements.class)
public abstract class AdvancementMixin {
    @Shadow private ServerPlayer player;

    @Inject(method = "award", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/advancements/AdvancementRewards;grant(Lnet/minecraft/server/level/ServerPlayer;)V"))
    private void barelycore$earned(net.minecraft.advancements.AdvancementHolder advancement, String criterion,
            CallbackInfoReturnable<Boolean> cir) {
        Events.ADVANCEMENT.forEach(listener -> listener.accept(player, advancement.id()));
    }
}
