package com.itmecasey.barelycore.forge.platform;

import com.itmecasey.barelycore.api.fluid.BarelyCoreFluid;
import com.itmecasey.barelycore.internal.platform.Platform;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fluids.ForgeFlowingFluid;
import net.minecraftforge.registries.ForgeRegistries;

/** Registers the parts of a fluid. From 26.4 one fluid object is both the source and the flowing form. */
final class ForgeFluids {
    private ForgeFluids() {
    }

    static BarelyCoreFluid create(Platform platform, String modId, String name, boolean withBucket) {
        var parts = new Parts();
        Supplier<FluidType> type = platform.register(modId, ForgeRegistries.Keys.FLUID_TYPES, name,
                id -> new FluidType(FluidType.Properties.create()));
        parts.fluid = platform.<Fluid, FlowingFluid>register(modId, Registries.FLUID, name, id -> {
            var properties = Fluid.Properties.of().soundEvent(SoundEvents.BUCKET_FILL).explosionResistance(100.0F);
            if (withBucket) {
                properties.bucketItem(ResourceKey.create(Registries.ITEM,
                        Identifier.fromNamespaceAndPath(modId, name + "_bucket")));
            }
            return new ForgeFlowingFluid(properties, new ForgeFlowingFluid.Properties(type).block(parts.block));
        });
        parts.block = platform.register(modId, Registries.BLOCK, name, id -> new LiquidBlock(parts.fluid.get(),
                BlockBehaviour.Properties.ofFullCopy(Blocks.WATER).setId(ResourceKey.create(Registries.BLOCK, id))));
        Supplier<Item> bucket = null;
        if (withBucket) {
            bucket = platform.<Item, Item>register(modId, Registries.ITEM, name + "_bucket",
                    id -> new BucketItem(parts.fluid.get(), new Item.Properties()
                            .setId(ResourceKey.create(Registries.ITEM, id)).stacksTo(1).craftRemainder(Items.BUCKET)));
        }
        return new BarelyCoreFluid(parts.fluid, parts.fluid, parts.block, bucket);
    }

    /** The suppliers the parts need from each other; filled before any registry event runs. */
    private static final class Parts {
        Supplier<FlowingFluid> fluid;
        Supplier<LiquidBlock> block;
    }
}
