package com.itmecasey.barelycore.fabric.platform;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;

/** A water-like fluid with the same spread and timing as NeoForge's default flowing fluid. */
abstract class FabricFluid extends FlowingFluid {
    /** The fluid's other parts, filled in as they are registered. */
    static final class Parts {
        Supplier<FlowingFluid> source;
        Supplier<FlowingFluid> flowing;
        Supplier<LiquidBlock> block;
        Supplier<Item> bucket;
    }

    final Parts parts;

    FabricFluid(Parts parts) {
        this.parts = parts;
    }

    @Override
    public Fluid getSource() {
        return parts.source.get();
    }

    @Override
    public Fluid getFlowing() {
        return parts.flowing.get();
    }

    @Override
    public Item getBucket() {
        return parts.bucket == null ? Items.AIR : parts.bucket.get();
    }

    @Override
    public boolean isSame(Fluid fluid) {
        return fluid == getSource() || fluid == getFlowing();
    }

    @Override
    protected boolean canConvertToSource(net.minecraft.world.level.Level level) {
        return false;
    }

    @Override
    protected void beforeDestroyingBlock(LevelAccessor level, BlockPos pos, BlockState state) {
        Block.dropResources(state, level, pos, state.hasBlockEntity() ? level.getBlockEntity(pos) : null);
    }

    @Override
    protected int getSlopeFindDistance(LevelReader level) {
        return 4;
    }

    @Override
    protected int getDropOff(LevelReader level) {
        return 1;
    }

    @Override
    public int getTickDelay(LevelReader level) {
        return 5;
    }

    @Override
    protected float getExplosionResistance() {
        return 1;
    }

    @Override
    protected BlockState createLegacyBlock(FluidState state) {
        return parts.block.get().defaultBlockState().setValue(LiquidBlock.LEVEL, getLegacyLevel(state));
    }

    @Override
    protected boolean canBeReplacedWith(FluidState state, BlockGetter level, BlockPos pos, Fluid other, Direction face) {
        return face == Direction.DOWN && !isSame(other);
    }

    @Override
    public java.util.Optional<SoundEvent> getPickupSound() {
        return java.util.Optional.of(SoundEvents.BUCKET_FILL);
    }

    static final class Source extends FabricFluid {
        Source(Parts parts) {
            super(parts);
        }

        @Override
        public int getAmount(FluidState state) {
            return 8;
        }

        @Override
        public boolean isSource(FluidState state) {
            return true;
        }
    }

    static final class Flowing extends FabricFluid {
        Flowing(Parts parts) {
            super(parts);
        }

        @Override
        protected void createFluidStateDefinition(StateDefinition.Builder<Fluid, FluidState> builder) {
            super.createFluidStateDefinition(builder);
            builder.add(LEVEL);
        }

        @Override
        public int getAmount(FluidState state) {
            return state.getValue(LEVEL);
        }

        @Override
        public boolean isSource(FluidState state) {
            return false;
        }
    }
}
