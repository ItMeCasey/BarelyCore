package com.itmecasey.barelycore.api.network;

import net.minecraft.resources.ResourceLocation;

/** Names one kind of payload. */
public record PayloadType<T extends BarelyCorePayload>(ResourceLocation id) {
}
