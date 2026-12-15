package com.itmecasey.barelycore.fabric.platform;

import com.itmecasey.barelycore.api.fluid.BarelyCoreFluid;
import com.itmecasey.barelycore.internal.platform.Platform;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;

/** Registers the parts of a fluid. */
final class FabricFluids {
    private FabricFluids() {
    }

    static BarelyCoreFluid create(Platform platform, String modId, String name, boolean withBucket) {
        var parts = new FabricFluid.Parts();
        parts.source = platform.<Fluid, FlowingFluid>register(modId, Registry.FLUID_REGISTRY, name,
                id -> new FabricFluid.Source(parts));
        parts.flowing = platform.<Fluid, FlowingFluid>register(modId, Registry.FLUID_REGISTRY, "flowing_" + name,
                id -> new FabricFluid.Flowing(parts));
        parts.block = platform.register(modId, Registry.BLOCK_REGISTRY, name, id -> new LiquidBlock(parts.source.get(),
                BlockBehaviour.Properties.copy(Blocks.WATER)));
        if (withBucket) {
            parts.bucket = platform.<Item, Item>register(modId, Registry.ITEM_REGISTRY, name + "_bucket",
                    id -> new BucketItem(parts.source.get(), new Item.Properties()
                            .stacksTo(1).craftRemainder(Items.BUCKET)));
        }
        return new BarelyCoreFluid(parts.source, parts.flowing, parts.block, parts.bucket);
    }
}
