package com.itmecasey.barelycore.api.compat;

import com.itmecasey.barelycore.internal.platform.Platform;
import java.nio.file.Path;
import java.util.Objects;

/** Optional-mod presence checks. */
public final class BarelyCoreMods {
    private BarelyCoreMods() {}

    /** Returns whether a mod ID is loaded; false before the loader's mod list is available. */
    public static boolean isLoaded(String modId) {
        return Platform.get().isModLoaded(Objects.requireNonNull(modId, "modId"));
    }

    public static Path gameDir() {
        return Platform.get().gameDir();
    }
}
