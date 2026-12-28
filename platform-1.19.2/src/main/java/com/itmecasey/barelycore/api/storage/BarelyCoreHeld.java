package com.itmecasey.barelycore.api.storage;

import com.itmecasey.barelycore.api.compat.BarelyCoreFluidStack;
import com.itmecasey.barelycore.internal.platform.Platform;
import java.util.Objects;
import java.util.function.Supplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Items that carry energy or fluid, such as batteries and tanks. Expose the item once, while the mod is being
 * constructed, and other mods' chargers and pipes can use it. The stored values live in Barely Core's item tags,
 * so the owning mod reads and writes them here. Reading another item in a player's hand goes through
 * {@code BarelyCoreTransfers}.
 */
public final class BarelyCoreHeld {
    private BarelyCoreHeld() {}

    public static void exposeEnergy(Supplier<? extends Item> item, int capacity, int maxInsert, int maxExtract) {
        if (capacity <= 0 || maxInsert < 0 || maxExtract < 0) {
            throw new IllegalArgumentException("Capacity must be positive and limits must not be negative");
        }
        Platform.get().exposeHeldEnergy(Objects.requireNonNull(item, "item"), capacity, maxInsert, maxExtract);
    }

    public static void exposeFluid(Supplier<? extends Item> item, int capacity) {
        if (capacity <= 0) throw new IllegalArgumentException("Capacity must be positive");
        Platform.get().exposeHeldFluid(Objects.requireNonNull(item, "item"), capacity);
    }

    public static int energy(ItemStack stack) {
        var tag = stack.getTag();
        return tag == null ? 0 : tag.getInt("barelycore:energy");
    }

    public static void setEnergy(ItemStack stack, int amount) {
        if (amount <= 0) stack.removeTagKey("barelycore:energy");
        else stack.getOrCreateTag().putInt("barelycore:energy", amount);
    }

    // BuiltInRegistries does not exist on 1.19.2; Registry is shared by Forge and Fabric here.
    @SuppressWarnings("deprecation")
    public static BarelyCoreFluidStack fluid(ItemStack stack) {
        var tag = stack.getTagElement("barelycore:fluid");
        if (tag == null) return BarelyCoreFluidStack.EMPTY;
        var id = net.minecraft.resources.ResourceLocation.tryParse(tag.getString("fluid"));
        var fluid = id == null ? net.minecraft.world.level.material.Fluids.EMPTY
                : net.minecraft.core.Registry.FLUID.get(id);
        int amount = tag.getInt("amount");
        return fluid == net.minecraft.world.level.material.Fluids.EMPTY || amount <= 0 ? BarelyCoreFluidStack.EMPTY
                : new BarelyCoreFluidStack(fluid, tag.getCompound("tag"), amount);
    }

    // BuiltInRegistries does not exist on 1.19.2; Registry is shared by Forge and Fabric here.
    @SuppressWarnings("deprecation")
    public static void setFluid(ItemStack stack, BarelyCoreFluidStack fluid) {
        if (fluid.isEmpty()) {
            stack.removeTagKey("barelycore:fluid");
            return;
        }
        var tag = new net.minecraft.nbt.CompoundTag();
        tag.putString("fluid", net.minecraft.core.Registry.FLUID.getKey(fluid.fluid()).toString());
        tag.put("tag", fluid.tag().copy());
        tag.putInt("amount", fluid.amount());
        stack.addTagElement("barelycore:fluid", tag);
    }
}
