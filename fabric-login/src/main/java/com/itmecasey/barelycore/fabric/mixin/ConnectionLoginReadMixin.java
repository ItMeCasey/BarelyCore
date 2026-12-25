package com.itmecasey.barelycore.fabric.mixin;

import io.netty.channel.Channel;
import net.minecraft.network.Connection;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.protocol.PacketFlow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fix for logins that hang for 30 seconds. When a client connects, the network thread turns auto read on while the
 * connecting thread turns it off for the login hello. If the first lands between the second and the task that clears the
 * read interest, the channel keeps auto read on without reading, and the server's first packet never arrives. One read
 * queued after the switch to LOGIN restores it; on a channel that already reads, it changes nothing.
 */
@Mixin(Connection.class)
public abstract class ConnectionLoginReadMixin {
    @Shadow private Channel channel;

    @Shadow public abstract PacketFlow getReceiving();

    @Shadow public abstract boolean isMemoryConnection();

    @Inject(method = "setProtocol", at = @At("TAIL"))
    private void barelycore$readAfterLoginSwitch(ConnectionProtocol protocol, CallbackInfo ci) {
        if (protocol != ConnectionProtocol.LOGIN || getReceiving() != PacketFlow.CLIENTBOUND || isMemoryConnection()) return;
        Channel connected = channel;
        connected.eventLoop().execute(() -> {
            if (connected.isOpen() && connected.config().isAutoRead()) connected.read();
        });
    }
}
