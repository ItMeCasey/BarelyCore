package com.itmecasey.barelycore.api.network;

/** A message between client and server. */
public interface BarelyCorePayload {
    PayloadType<? extends BarelyCorePayload> type();
}
