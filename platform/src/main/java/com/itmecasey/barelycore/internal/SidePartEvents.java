package com.itmecasey.barelycore.internal;

import com.itmecasey.barelycore.api.event.BarelyCoreEvents;
import com.itmecasey.barelycore.api.pipe.SidePart;
import com.itmecasey.barelycore.api.pipe.SidePartHost;
import com.itmecasey.barelycore.internal.compat.FloraCompat;
import net.minecraft.sounds.SoundSource;

/** Breaking a side part takes off that part and leaves the pipe. */
public final class SidePartEvents {
    private static boolean installed;

    private SidePartEvents() {
    }

    public static synchronized void install() {
        if (installed) {
            return;
        }
        installed = true;
        BarelyCoreEvents.blockBreakLate((level, player, pos, state) -> {
            if (level.isClientSide() || player == null || !(level.getBlockEntity(pos) instanceof SidePartHost host)) {
                return false;
            }
            SidePart part = host.parts().lookedAt(player);
            if (part == null) {
                return false;
            }
            var item = part.item();
            host.parts().remove(part.side());
            if (!player.hasInfiniteMaterials()) {
                host.parts().drop(item);
            }
            level.playSound(null, pos, FloraCompat.metalBreakSound(), SoundSource.BLOCKS, 1, 1);
            return true;
        });
    }
}
