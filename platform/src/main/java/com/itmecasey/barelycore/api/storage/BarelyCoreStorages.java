package com.itmecasey.barelycore.api.storage;

import com.itmecasey.barelycore.api.compat.BarelyCoreEnergyStorage;
import com.itmecasey.barelycore.api.compat.BarelyCoreFluidStorage;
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

    /**
     * Exposes a custom or view-based fluid storage (such as an input-only or multi-tank view). {@link BarelyCoreTank}
     * instances still receive full transaction rollback on NeoForge and Fabric; custom implementations do not.
     */
    public static <T extends BlockEntity> void exposeFluidStorage(Supplier<? extends BlockEntityType<T>> type,
            BiFunction<? super T, Direction, ? extends BarelyCoreFluidStorage> storage) {
        Platform.get().exposeFluidStorage(Objects.requireNonNull(type, "type"), Objects.requireNonNull(storage, "storage"));
    }

    /**
     * Exposes a custom or view-based energy storage. {@link BarelyCoreBattery} instances still receive full transaction
     * rollback on NeoForge and Fabric; custom implementations do not.
     */
    public static <T extends BlockEntity> void exposeEnergyStorage(Supplier<? extends BlockEntityType<T>> type,
            BiFunction<? super T, Direction, ? extends BarelyCoreEnergyStorage> storage) {
        Platform.get().exposeEnergyStorage(Objects.requireNonNull(type, "type"), Objects.requireNonNull(storage, "storage"));
    }

    /**
     * Tells other mods that what a block entity offers has changed: a side opened or closed, or its storage object was
     * replaced. Pipes and cables keep the storage they found until this is called. Not needed when only the contents change.
     */
    public static void changed(BlockEntity entity) {
        Platform.get().storagesChanged(Objects.requireNonNull(entity, "entity"));
    }
}
