package com.itmecasey.barelycore.neoforge.platform;

import com.itmecasey.barelycore.api.fluid.BarelyCoreFluid;
import com.itmecasey.barelycore.internal.platform.Platform;
import java.util.function.Supplier;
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
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Registers the parts of a fluid. */
final class NeoForgeFluids {
    private NeoForgeFluids() {
    }

    static BarelyCoreFluid create(Platform platform, String modId, String name, boolean withBucket) {
        var parts = new Parts();
        Supplier<FluidType> type = platform.register(modId, NeoForgeRegistries.Keys.FLUID_TYPES, name,
                id -> new FluidType(FluidType.Properties.create()));
        Supplier<BaseFlowingFluid.Properties> properties = () -> {
            var made = new BaseFlowingFluid.Properties(type, parts.source, parts.flowing).block(parts.block);
            return withBucket ? made.bucket(parts.bucket) : made;
        };
        parts.source = platform.<Fluid, FlowingFluid>register(modId, Registries.FLUID, name,
                id -> new BaseFlowingFluid.Source(properties.get()));
        parts.flowing = platform.<Fluid, FlowingFluid>register(modId, Registries.FLUID, "flowing_" + name,
                id -> new BaseFlowingFluid.Flowing(properties.get()));
        parts.block = platform.register(modId, Registries.BLOCK, name, id -> new LiquidBlock(parts.source.get(),
                BlockBehaviour.Properties.ofFullCopy(Blocks.WATER).setId(ResourceKey.create(Registries.BLOCK, id))));
        if (withBucket) {
            parts.bucket = platform.<Item, Item>register(modId, Registries.ITEM, name + "_bucket",
                    id -> new BucketItem(parts.source.get(), new Item.Properties()
                            .setId(ResourceKey.create(Registries.ITEM, id)).stacksTo(1).craftRemainder(Items.BUCKET)));
        }
        return new BarelyCoreFluid(parts.source, parts.flowing, parts.block, parts.bucket);
    }

    /** The suppliers a fluid's parts need from each other; filled before any registry event runs. */
    private static final class Parts {
        Supplier<FlowingFluid> source;
        Supplier<FlowingFluid> flowing;
        Supplier<LiquidBlock> block;
        Supplier<Item> bucket;
    }
}
