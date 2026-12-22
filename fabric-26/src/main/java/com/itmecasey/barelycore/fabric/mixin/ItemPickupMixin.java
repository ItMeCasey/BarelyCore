package com.itmecasey.barelycore.fabric.mixin;

import com.itmecasey.barelycore.internal.Events;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fabric has no pickup event, so Core's is raised from the item's own touch check. */
@Mixin(ItemEntity.class)
public abstract class ItemPickupMixin {
    @Unique
    private ItemStack barelycore$offered = ItemStack.EMPTY;

    @Inject(method = "playerTouch", at = @At("HEAD"), cancellable = true)
    private void barelycore$pickup(Player toucher, CallbackInfo ci) {
        ItemEntity item = (ItemEntity) (Object) this;
        if (!(toucher instanceof ServerPlayer player) || item.hasPickUpDelay()) {
            return;
        }
        barelycore$offered = item.getItem().copy();
        for (var listener : Events.ITEM_PICKUP) {
            if (listener.onPickup(player, item)) {
                ci.cancel();
                return;
            }
        }
    }

    @Inject(method = "playerTouch", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;take(Lnet/minecraft/world/entity/Entity;I)V"))
    private void barelycore$pickedUp(Player taker, CallbackInfo ci) {
        int taken = barelycore$offered.getCount() - ((ItemEntity) (Object) this).getItem().getCount();
        if (taken > 0 && taker instanceof ServerPlayer player) {
            ItemStack stack = barelycore$offered.copyWithCount(taken);
            Events.ITEM_PICKED_UP.forEach(listener -> listener.accept(player, stack));
        }
    }
}
