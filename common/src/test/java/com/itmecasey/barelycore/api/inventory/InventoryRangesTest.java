package com.itmecasey.barelycore.api.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class InventoryRangesTest {
    @Test
    void slotRangesAreHalfOpen() {
        SlotRange range = new SlotRange(4, 7);
        assertEquals(3, range.size());
        assertTrue(range.contains(4));
        assertTrue(range.contains(6));
        assertFalse(range.contains(7));
        assertThrows(IllegalArgumentException.class, () -> new SlotRange(-1, 2));
        assertThrows(IllegalArgumentException.class, () -> new SlotRange(3, 2));
    }

    @Test
    void playerRangesRouteBetweenInventoryAndHotbar() {
        PlayerInventorySlots player = new PlayerInventorySlots(new SlotRange(10, 37), new SlotRange(37, 46));
        assertEquals(new SlotRange(10, 46), player.all());
        assertEquals(new SlotRange(37, 46), player.opposite(10));
        assertEquals(new SlotRange(10, 37), player.opposite(45));
        assertThrows(IllegalArgumentException.class, () -> player.opposite(9));
        assertThrows(IllegalArgumentException.class,
            () -> new PlayerInventorySlots(new SlotRange(0, 26), new SlotRange(26, 35)));
    }

    @Test
    void menuTransferRoutingUsesExpectedRangesAndDirection() {
        PlayerInventorySlots player = new PlayerInventorySlots(new SlotRange(8, 35), new SlotRange(35, 44));
        SlotRange machine = new SlotRange(0, 8);
        int[] call = new int[3];
        MenuTransfers.Transfer<String> transfer = (stack, start, end, reverse) -> {
            call[0] = start;
            call[1] = end;
            call[2] = reverse ? 1 : 0;
            return true;
        };

        assertTrue(MenuTransfers.moveBetweenMachineAndPlayer(transfer, "stack", machine, player, 2));
        assertArrayEquals(new int[] {8, 44, 1}, call);
        assertTrue(MenuTransfers.moveBetweenMachineAndPlayer(transfer, "stack", machine, player, 40));
        assertArrayEquals(new int[] {0, 8, 0}, call);
        assertThrows(IllegalArgumentException.class,
            () -> MenuTransfers.moveBetweenMachineAndPlayer(transfer, "stack", machine, player, 50));
    }
}
