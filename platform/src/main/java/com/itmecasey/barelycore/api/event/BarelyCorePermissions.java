package com.itmecasey.barelycore.api.event;

import com.itmecasey.barelycore.internal.Events;
import com.itmecasey.barelycore.internal.platform.Platform;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;

/**
 * Asks claim and protection mods whether a player may change a block, by posting the loader's own event for the action and
 * seeing whether anything cancels it. For tools that change blocks without the game's usual click or break. Nothing is broken,
 * placed or used by asking. {@link BarelyCoreEvents#rightClickBlock} and {@link BarelyCoreEvents#blockBreakLate} listeners are
 * not run, because those do things. On the client the answer is always yes; the server decides.
 */
public final class BarelyCorePermissions {
    private BarelyCorePermissions() {}

    public static boolean mayBreak(Player player, BlockPos pos) {
        return ask(player, pos, Platform.BlockAction.BREAK);
    }

    /** On Fabric, which has no place event, this asks the same as {@link #mayUse}. */
    public static boolean mayPlace(Player player, BlockPos pos) {
        return ask(player, pos, Platform.BlockAction.PLACE);
    }

    public static boolean mayUse(Player player, BlockPos pos) {
        return ask(player, pos, Platform.BlockAction.USE);
    }

    private static boolean ask(Player player, BlockPos pos, Platform.BlockAction action) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(pos, "pos");
        if (player.level().isClientSide()) return true;
        boolean before = Events.asking;
        Events.asking = true;
        try {
            return Platform.get().permits(player, pos, action);
        } finally {
            Events.asking = before;
        }
    }
}
