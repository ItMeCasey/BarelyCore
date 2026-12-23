package com.itmecasey.barelycore.api.pipe;

import com.itmecasey.barelycore.api.event.BarelyCorePermissions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * The item of a {@link SidePart}. Clicked on a pipe it goes on the side that was clicked; clicked on a machine it goes on
 * the pipe beside it, facing the machine.
 */
public class SidePartItem extends Item {
    private final java.util.function.Supplier<SidePartType> type;

    public SidePartItem(java.util.function.Supplier<SidePartType> type, Properties properties) {
        super(properties);
        this.type = type;
    }

    public SidePartType partType() {
        return type.get();
    }

    /** The part to place for a stack. Override it to give the part what the stack carries. */
    protected SidePart create(ItemStack stack) {
        return partType().create();
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Direction side = context.getClickedFace();
        if (!(level.getBlockEntity(pos) instanceof SidePartHost)) {
            pos = pos.relative(side);
            side = side.getOpposite();
        }
        Player player = context.getPlayer();
        if (!(level.getBlockEntity(pos) instanceof SidePartHost host) || !host.takesPart(partType(), side)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (player instanceof ServerPlayer && (!player.mayBuild() || !BarelyCorePermissions.mayPlace(player, pos))) {
            return InteractionResult.FAIL;
        }
        ItemStack stack = context.getItemInHand();
        host.parts().add(side, create(stack));
        if (player == null || !player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        level.playSound(null, pos, SoundEvents.METAL_PLACE, SoundSource.BLOCKS, 1, 1);
        return InteractionResult.CONSUME;
    }
}
