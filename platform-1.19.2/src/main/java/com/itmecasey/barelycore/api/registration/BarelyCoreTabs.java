package com.itmecasey.barelycore.api.registration;

import com.itmecasey.barelycore.internal.platform.Platform;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

/** Creative tabs. Call while the mod is being constructed. 1.19.2 cannot add items to tabs that already exist. */
public final class BarelyCoreTabs {
    private BarelyCoreTabs() {}

    /** Registers a new tab. */
    public static Supplier<CreativeModeTab> register(String modId, String name, Component title,
            Supplier<? extends ItemLike> icon, Consumer<com.itmecasey.barelycore.api.registration.TabOutput> items) {
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(icon, "icon");
        Objects.requireNonNull(items, "items");
        return Platform.get().creativeTab(modId, name, title, () -> new ItemStack(icon.get()), items);
    }
}
