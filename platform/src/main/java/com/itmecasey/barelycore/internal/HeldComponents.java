package com.itmecasey.barelycore.internal;

import com.itmecasey.barelycore.api.compat.BarelyCoreFluidStack;
import com.itmecasey.barelycore.api.registration.BarelyCoreRegistrations;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;

/** The data components that hold an item's energy and fluid on every loader. Core registers them at start. */
public final class HeldComponents {
    private static final Codec<BarelyCoreFluidStack> FLUID_CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BuiltInRegistries.FLUID.byNameCodec().fieldOf("fluid").forGetter(BarelyCoreFluidStack::fluid),
            DataComponentPatch.CODEC.optionalFieldOf("components", DataComponentPatch.EMPTY)
                    .forGetter(BarelyCoreFluidStack::components),
            Codec.INT.fieldOf("amount").forGetter(BarelyCoreFluidStack::amount))
            .apply(instance, BarelyCoreFluidStack::new));

    public static Supplier<DataComponentType<Integer>> ENERGY;
    public static Supplier<DataComponentType<BarelyCoreFluidStack>> FLUID;

    private HeldComponents() {}

    public static void register() {
        ENERGY = BarelyCoreRegistrations.register("barelycore", Registries.DATA_COMPONENT_TYPE, "energy",
                id -> DataComponentType.<Integer>builder().persistent(Codec.INT)
                        .networkSynchronized(ByteBufCodecs.VAR_INT).build());
        FLUID = BarelyCoreRegistrations.register("barelycore", Registries.DATA_COMPONENT_TYPE, "fluid",
                id -> DataComponentType.<BarelyCoreFluidStack>builder().persistent(FLUID_CODEC)
                        .networkSynchronized(ByteBufCodecs.fromCodecWithRegistries(FLUID_CODEC)).build());
    }
}
