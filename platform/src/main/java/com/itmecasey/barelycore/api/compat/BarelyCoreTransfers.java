package com.itmecasey.barelycore.api.compat;

import com.itmecasey.barelycore.internal.platform.Platform;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Looks up the item, fluid and energy storage a block exposes through the loader's standard sided lookup. On NeoForge, a
 * transfer made while the caller has a transaction open takes effect only if that transaction commits.
 */
public final class BarelyCoreTransfers {
    private BarelyCoreTransfers() {}

    /** The item storage visible from {@code side}, or {@code null} when there is none. */
    public static BarelyCoreItemStorage items(Level level, BlockPos pos, Direction side) {
        Objects.requireNonNull(level, "level");
        Objects.requireNonNull(pos, "pos");
        return Platform.get().items(level, pos, side);
    }

    /** The fluid storage visible from {@code side}, or {@code null} when there is none. */
    public static BarelyCoreFluidStorage fluids(Level level, BlockPos pos, Direction side) {
        Objects.requireNonNull(level, "level");
        Objects.requireNonNull(pos, "pos");
        return Platform.get().fluids(level, pos, side);
    }

    /** The energy storage of the item a player holds, or {@code null}. Changes are written back to the player's hand. */
    public static BarelyCoreEnergyStorage energy(Player player, InteractionHand hand) {
        return Platform.get().heldEnergy(Objects.requireNonNull(player, "player"), Objects.requireNonNull(hand, "hand"));
    }

    /** The fluid storage of the item a player holds, or {@code null}. A bucket may be swapped for its filled form. */
    public static BarelyCoreFluidStorage fluids(Player player, InteractionHand hand) {
        return Platform.get().heldFluids(Objects.requireNonNull(player, "player"), Objects.requireNonNull(hand, "hand"));
    }

    /**
     * The fluid storage of {@code stack}, or {@code null} when it has none. Intended for read-only inspection and
     * simulation (such as checking whether a stack can be filled); any non-simulated transfer operates only on an
     * internal copy and never mutates {@code stack} or swaps its item.
     */
    public static BarelyCoreFluidStorage fluids(ItemStack stack) {
        Objects.requireNonNull(stack, "stack");
        return stack.isEmpty() ? null : Platform.get().itemFluids(stack);
    }

    /** The energy storage visible from {@code side}, or {@code null} when there is none. */
    public static BarelyCoreEnergyStorage energy(Level level, BlockPos pos, Direction side) {
        Objects.requireNonNull(level, "level");
        Objects.requireNonNull(pos, "pos");
        return Platform.get().energy(level, pos, side);
    }
}
