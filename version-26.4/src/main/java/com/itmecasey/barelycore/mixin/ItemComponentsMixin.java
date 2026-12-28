package com.itmecasey.barelycore.mixin;

import com.itmecasey.barelycore.internal.Compostables;
import com.itmecasey.barelycore.internal.Fuels;
import com.itmecasey.barelycore.internal.compat.FloraCompat;
import java.util.Map;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentInitializers;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Adds the compost chance to an item's own components while the game builds them. Servers do that before a world loads and on
 * every reload, clients when they join, so both agree and no stack is left with the item's old components.
 */
@Mixin(DataComponentInitializers.class)
abstract class ItemComponentsMixin {
    @Inject(method = "runInitializers", at = @At("RETURN"))
    private void barelycore$compostables(HolderLookup.Provider context,
            CallbackInfoReturnable<Map<ResourceKey<?>, DataComponentMap.Builder>> result) {
        Compostables.forEach((item, chance) -> BuiltInRegistries.ITEM.getResourceKey(item).ifPresent(key -> {
            DataComponentMap.Builder components = result.getReturnValue().get(key);
            if (components != null) {
                FloraCompat.compostable(components, chance);
            }
        }));
        Fuels.forEach((item, ticks) -> BuiltInRegistries.ITEM.getResourceKey(item).ifPresent(key -> {
            DataComponentMap.Builder components = result.getReturnValue().get(key);
            if (components != null) {
                FloraCompat.fuel(components, ticks);
            }
        }));
    }
}
