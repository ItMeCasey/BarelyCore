package com.itmecasey.barelycore.api.client;

import com.itmecasey.barelycore.internal.KeyState;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Draws an item as another one, wherever items are drawn. Only the picture changes: clicks, counts and tooltips see the real item. */
public final class ItemDrawing {
    private static final Map<Supplier<? extends Item>, UnaryOperator<ItemStack>> WAITING = new java.util.LinkedHashMap<>();
    private static final Map<Item, UnaryOperator<ItemStack>> REPLACED = new IdentityHashMap<>();

    private ItemDrawing() {
    }

    /** {@code picture} gets the stack to draw and returns what to draw, or the same stack. It is asked every time, so keep it quick. */
    public static synchronized void replace(Supplier<? extends Item> item, UnaryOperator<ItemStack> picture) {
        WAITING.put(item, picture);
    }

    /** What is drawn for a stack. Core's own hook asks this. */
    public static ItemStack drawn(ItemStack stack) {
        if (!WAITING.isEmpty()) {
            register();
        }
        UnaryOperator<ItemStack> picture = REPLACED.isEmpty() || stack.isEmpty() ? null : REPLACED.get(stack.getItem());
        return picture == null ? stack : picture.apply(stack);
    }

    private static synchronized void register() {
        WAITING.forEach((item, picture) -> REPLACED.put(item.get(), picture));
        WAITING.clear();
    }

    /** Whether the player holds a key down, also while a screen is open. */
    public static boolean held(KeyMapping key) {
        return key.isDown() || KeyState.down(key.saveString());
    }

    /** Whether the player holds the key they sneak with, also while a screen is open. */
    public static boolean sneakHeld() {
        return held(Minecraft.getInstance().options.keyShift);
    }
}
