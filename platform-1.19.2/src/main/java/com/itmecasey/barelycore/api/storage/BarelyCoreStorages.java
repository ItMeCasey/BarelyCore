package com.itmecasey.barelycore.api.storage;

import com.itmecasey.barelycore.internal.platform.Platform;
import java.util.Objects;
import java.util.function.BiFunction;
import java.util.function.Supplier;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * Offers a block entity's storage to hoppers, pipes and cables through the loader's standard sided lookup. Call while
 * the mod is being constructed. The function gets the block entity and the side asked for (which may be {@code null}) and
 * returns the storage for that side, or {@code null} for none. Items are offered as an ordinary vanilla container; make
 * it a {@code WorldlyContainer} to limit what each side may do.
 */
public final class BarelyCoreStorages {
    private BarelyCoreStorages() {}

    public static <T extends BlockEntity> void exposeItems(Supplier<? extends BlockEntityType<T>> type,
            BiFunction<? super T, Direction, ? extends Container> storage) {
        Platform.get().exposeItems(Objects.requireNonNull(type, "type"), Objects.requireNonNull(storage, "storage"));
    }

    public static <T extends BlockEntity> void exposeFluids(Supplier<? extends BlockEntityType<T>> type,
            BiFunction<? super T, Direction, BarelyCoreTank> storage) {
        Platform.get().exposeFluids(Objects.requireNonNull(type, "type"), Objects.requireNonNull(storage, "storage"));
    }

    public static <T extends BlockEntity> void exposeEnergy(Supplier<? extends BlockEntityType<T>> type,
            BiFunction<? super T, Direction, BarelyCoreBattery> storage) {
        Platform.get().exposeEnergy(Objects.requireNonNull(type, "type"), Objects.requireNonNull(storage, "storage"));
    }
}
