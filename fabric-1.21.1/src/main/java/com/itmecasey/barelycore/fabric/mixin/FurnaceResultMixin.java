package com.itmecasey.barelycore.fabric.mixin;

import com.itmecasey.barelycore.internal.Events;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.FurnaceResultSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fabric has no event for taking a furnace result, so Core's is raised where the game counts it. */
@Mixin(FurnaceResultSlot.class)
public abstract class FurnaceResultMixin {
    @Shadow @Final private Player player;
    @Shadow private int removeCount;

    @Inject(method = "checkTakeAchievements", at = @At("HEAD"))
    private void barelycore$crafted(ItemStack stack, CallbackInfo ci) {
        if (removeCount > 0 && !stack.isEmpty() && player instanceof ServerPlayer taker) {
            Events.ITEM_CRAFTED.forEach(listener -> listener.accept(taker, stack));
        }
    }
}
