package com.itmecasey.barelycore.fabric.mixin;

import com.itmecasey.barelycore.internal.Events;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fabric has no pickup event, so Core's is raised from the item's own touch check. */
@Mixin(ItemEntity.class)
public abstract class ItemPickupMixin {
    @Inject(method = "playerTouch", at = @At("HEAD"), cancellable = true)
    private void barelycore$pickup(Player toucher, CallbackInfo ci) {
        ItemEntity item = (ItemEntity) (Object) this;
        if (!(toucher instanceof ServerPlayer player) || item.hasPickUpDelay()) {
            return;
        }
        for (var listener : Events.ITEM_PICKUP) {
            if (listener.onPickup(player, item)) {
                ci.cancel();
                return;
            }
        }
    }
}
