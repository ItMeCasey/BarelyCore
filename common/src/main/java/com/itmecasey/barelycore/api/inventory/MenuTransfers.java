package com.itmecasey.barelycore.api.inventory;

/** Validated slot-range routing around a menu's existing transfer method. */
public final class MenuTransfers {
    private MenuTransfers() {
    }

    /** Method reference to a menu subclass's stack transfer implementation. */
    @FunctionalInterface
    public interface Transfer<S> {
        boolean move(S stack, int start, int end, boolean reverse);
    }

    /** Applies the supplied stack merge behavior to the destination half-open range. */
    public static <S> boolean move(Transfer<S> transfer, S stack, SlotRange destination, boolean reverse) {
        if (transfer == null) throw new NullPointerException("transfer");
        if (stack == null) throw new NullPointerException("stack");
        if (destination == null) throw new NullPointerException("destination");
        return transfer.move(stack, destination.start(), destination.end(), reverse);
    }

    /** Routes a shift-click between machine and standard player inventory ranges. */
    public static <S> boolean moveBetweenMachineAndPlayer(Transfer<S> transfer, S stack,
            SlotRange machine, PlayerInventorySlots player, int sourceSlot) {
        if (machine == null) throw new NullPointerException("machine");
        if (player == null) throw new NullPointerException("player");
        if (machine.end() > player.all().start()) throw new IllegalArgumentException("Machine range overlaps player slots");
        if (machine.contains(sourceSlot)) return move(transfer, stack, player.all(), true);
        if (player.inventory().contains(sourceSlot) || player.hotbar().contains(sourceSlot)) {
            return move(transfer, stack, machine, false);
        }
        throw new IllegalArgumentException("Source slot is outside the machine and player ranges: " + sourceSlot);
    }
}
