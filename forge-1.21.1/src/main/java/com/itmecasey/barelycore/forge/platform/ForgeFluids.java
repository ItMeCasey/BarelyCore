package com.itmecasey.barelycore.forge.platform;

import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraft.resources.ResourceLocation;
import java.util.function.Consumer;
import com.itmecasey.barelycore.api.fluid.BarelyCoreFluid;
import com.itmecasey.barelycore.internal.platform.Platform;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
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

/** Registers the parts of a fluid. */
final class ForgeFluids {
    private ForgeFluids() {
    }

    static BarelyCoreFluid create(Platform platform, String modId, String name, int rgbTint, boolean withBucket) {
        var parts = new Parts();
        Supplier<FluidType> type = platform.register(modId, ForgeRegistries.Keys.FLUID_TYPES, name,
                id -> new FluidType(FluidType.Properties.create()) {
                    @Override
                    public void initializeClient(Consumer<IClientFluidTypeExtensions> consumer) {
                        consumer.accept(new IClientFluidTypeExtensions() {
                            @Override
                            public ResourceLocation getStillTexture() {
                                return ResourceLocation.withDefaultNamespace("block/water_still");
                            }

                            @Override
                            public ResourceLocation getFlowingTexture() {
                                return ResourceLocation.withDefaultNamespace("block/water_flow");
                            }

                            @Override
                            public ResourceLocation getOverlayTexture() {
                                return ResourceLocation.withDefaultNamespace("block/water_overlay");
                            }

                            @Override
                            public int getTintColor() {
                                return 0xFF000000 | rgbTint;
                            }
                        });
                    }
                });
        Supplier<ForgeFlowingFluid.Properties> properties = () -> {
            var made = new ForgeFlowingFluid.Properties(type, parts.source, parts.flowing).block(parts.block);
            return withBucket ? made.bucket(parts.bucket) : made;
        };
        parts.source = platform.<Fluid, FlowingFluid>register(modId, Registries.FLUID, name,
                id -> new ForgeFlowingFluid.Source(properties.get()));
        parts.flowing = platform.<Fluid, FlowingFluid>register(modId, Registries.FLUID, "flowing_" + name,
                id -> new ForgeFlowingFluid.Flowing(properties.get()));
        parts.block = platform.register(modId, Registries.BLOCK, name, id -> new LiquidBlock(parts.source.get(),
                BlockBehaviour.Properties.ofFullCopy(Blocks.WATER)));
        if (withBucket) {
            parts.bucket = platform.<Item, Item>register(modId, Registries.ITEM, name + "_bucket",
                    id -> new BucketItem(parts.source.get(), new Item.Properties()
                            .stacksTo(1).craftRemainder(Items.BUCKET)));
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
