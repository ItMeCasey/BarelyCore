package com.itmecasey.barelycore.api.registration;

import com.itmecasey.barelycore.internal.Events;
import com.itmecasey.barelycore.internal.platform.Platform;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

/** Creative tabs. Call while the mod is being constructed. */
public final class BarelyCoreTabs {
    private BarelyCoreTabs() {}

    /** Registers a new tab. */
    public static Supplier<CreativeModeTab> register(String modId, String name, Component title,
            Supplier<? extends ItemLike> icon, Consumer<CreativeModeTab.Output> items) {
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(icon, "icon");
        Objects.requireNonNull(items, "items");
        return BarelyCoreRegistrations.register(modId, Registries.CREATIVE_MODE_TAB, name, id -> Platform.get()
                .creativeTab().title(title).icon(() -> new ItemStack(icon.get()))
                .displayItems((parameters, output) -> items.accept(output)).build());
    }

    /** Adds items to an existing tab, vanilla's or another mod's. */
    @SafeVarargs
    public static void addTo(ResourceKey<CreativeModeTab> tab, Supplier<? extends ItemLike>... items) {
        Events.TAB_ITEMS.add(new Events.TabItems(Objects.requireNonNull(tab, "tab"), List.of(items)));
    }
}
