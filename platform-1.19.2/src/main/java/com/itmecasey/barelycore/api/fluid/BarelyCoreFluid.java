package com.itmecasey.barelycore.api.fluid;

import java.util.function.Supplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.material.FlowingFluid;

/** The registered parts of a fluid. {@code bucket} is {@code null} for a fluid registered without one. */
public record BarelyCoreFluid(Supplier<FlowingFluid> source, Supplier<FlowingFluid> flowing,
        Supplier<LiquidBlock> block, Supplier<Item> bucket) {
}
