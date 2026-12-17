package com.itmecasey.barelycore.forge;

import com.mojang.logging.LogUtils;
import io.netty.channel.Channel;
import io.netty.channel.nio.AbstractNioChannel;
import net.minecraft.network.Connection;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.protocol.PacketFlow;
import org.slf4j.Logger;

import java.lang.reflect.Method;
import java.nio.channels.SelectionKey;

/**
 * Fix for logins that hang for 30 seconds on Forge 47 and NeoForge 47.1.
 *
 * <p>Both patch {@code Connection.setProtocol} to turn auto read on in a queued task. On the client, the task queued when
 * the channel becomes active can run after the login hello turned auto read off but before the {@code clearReadPending}
 * that doing so queued. That leaves the channel with auto read on and no read interest, and the task queued by the switch
 * to LOGIN does nothing because auto read is already on, so the server's first packet is never read.
 *
 * <p>The switch to LOGIN runs on the event loop after that clear, so a read issued from a task queued there restores the
 * read interest. On a channel that already has it, the read changes nothing.
 */
public final class LoginReadFix {
    private static final Logger LOGGER = LogUtils.getLogger();

    private LoginReadFix() {}

    /** Called at the end of {@code Connection.setProtocol}, after the loader queued its auto read task. */
    public static void afterSetProtocol(Connection connection, ConnectionProtocol protocol) {
        if (protocol != ConnectionProtocol.LOGIN || connection.getReceiving() != PacketFlow.CLIENTBOUND
                || connection.isMemoryConnection()) {
            return;
        }
        Channel channel = connection.channel();
        if (channel == null) return;
        channel.eventLoop().execute(() -> {
            if (!channel.isOpen() || !channel.config().isAutoRead()
                    || channel.attr(Connection.ATTRIBUTE_PROTOCOL).get() != ConnectionProtocol.LOGIN) {
                return;
            }
            boolean stuck = lacksReadInterest(channel);
            channel.read();
            if (stuck) LOGGER.debug("Login connection had auto read on but no read interest; issued a read");
        });
    }

    /** Only for the log line. False when it cannot tell (another transport, or Netty internals out of reach). */
    private static boolean lacksReadInterest(Channel channel) {
        if (!(channel instanceof AbstractNioChannel)) return false;
        try {
            Method method = AbstractNioChannel.class.getDeclaredMethod("selectionKey");
            method.setAccessible(true);
            SelectionKey key = (SelectionKey) method.invoke(channel);
            return key != null && key.isValid() && (key.interestOps() & SelectionKey.OP_READ) == 0;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return false;
        }
    }
}
