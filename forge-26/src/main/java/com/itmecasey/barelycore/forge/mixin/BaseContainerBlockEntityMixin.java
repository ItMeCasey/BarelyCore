package com.itmecasey.barelycore.forge.mixin;

import com.itmecasey.barelycore.forge.platform.ForgePlatform;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Forge answers the item handler of every {@link BaseContainerBlockEntity} itself, with an unsided wrapper of the
 * container, before the capabilities attached to the block entity are asked. A type whose items a mod exposes through
 * {@code BarelyCoreStorages.exposeItems} would then ignore its side rules and let every face reach every slot. For those
 * types the attached capabilities answer instead; every other container is untouched.
 */
@Mixin(BaseContainerBlockEntity.class)
public abstract class BaseContainerBlockEntityMixin extends BlockEntity {
    protected BaseContainerBlockEntityMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Inject(method = "getCapability", at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private <T> void barelycore$exposedItems(Capability<T> cap, Direction side, CallbackInfoReturnable<LazyOptional<T>> cir) {
        if (cap == ForgeCapabilities.ITEM_HANDLER && ForgePlatform.exposesItems(this.getType())) {
            cir.setReturnValue(super.getCapability(cap, side));
        }
    }
}
