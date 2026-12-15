package com.itmecasey.barelycore.fabric.platform;

import com.itmecasey.barelycore.api.fluid.BarelyCoreFluid;
import com.itmecasey.barelycore.internal.platform.Platform;
import net.minecraft.core.registries.Registries;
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
        parts.source = platform.<Fluid, FlowingFluid>register(modId, Registries.FLUID, name,
                id -> new FabricFluid.Source(parts));
        parts.flowing = platform.<Fluid, FlowingFluid>register(modId, Registries.FLUID, "flowing_" + name,
                id -> new FabricFluid.Flowing(parts));
        parts.block = platform.register(modId, Registries.BLOCK, name, id -> new LiquidBlock(parts.source.get(),
                BlockBehaviour.Properties.ofFullCopy(Blocks.WATER).setId(ResourceKey.create(Registries.BLOCK, id))));
        if (withBucket) {
            parts.bucket = platform.<Item, Item>register(modId, Registries.ITEM, name + "_bucket",
                    id -> new BucketItem(parts.source.get(), new Item.Properties()
                            .setId(ResourceKey.create(Registries.ITEM, id)).stacksTo(1).craftRemainder(Items.BUCKET)));
        }
        return new BarelyCoreFluid(parts.source, parts.flowing, parts.block, parts.bucket);
    }
}
