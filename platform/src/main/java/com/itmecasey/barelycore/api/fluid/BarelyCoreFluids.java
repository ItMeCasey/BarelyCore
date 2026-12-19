package com.itmecasey.barelycore.api.fluid;

import com.itmecasey.barelycore.api.registration.ResourceIds;
import com.itmecasey.barelycore.internal.platform.Platform;

/**
 * Registers a water-like fluid drawn with the vanilla water textures in the given tint: source, flowing form, liquid
 * block and, unless left out, a bucket named {@code <name>_bucket}. On Forge and NeoForge 26.x, buckets without a
 * mod-supplied item model automatically use Barely Core's shared tinted bucket model. Call while the mod is being
 * constructed. The mod supplies the names. A fluid that needs its own physics uses the loader's API directly.
 */
public final class BarelyCoreFluids {
    private BarelyCoreFluids() {}

    public static BarelyCoreFluid register(String modId, String name, int rgbTint) {
        return register(modId, name, rgbTint, true);
    }

    public static BarelyCoreFluid registerWithoutBucket(String modId, String name, int rgbTint) {
        return register(modId, name, rgbTint, false);
    }

    private static BarelyCoreFluid register(String modId, String name, int rgbTint, boolean bucket) {
        ResourceIds.resource(modId, name);
        if ((rgbTint & 0xFF000000) != 0) throw new IllegalArgumentException("rgbTint must be a 24-bit RGB value");
        return Platform.get().fluid(modId, name, rgbTint, bucket);
    }
}
