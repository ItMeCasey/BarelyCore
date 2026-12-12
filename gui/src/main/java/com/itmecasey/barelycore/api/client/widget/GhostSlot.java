package com.itmecasey.barelycore.api.client.widget;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.CoreWidget;
import com.itmecasey.barelycore.api.client.MouseKey;
import com.itmecasey.barelycore.api.client.Panels;
import com.itmecasey.barelycore.api.client.screen.GhostTarget;
import com.itmecasey.barelycore.api.layout.Rect;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * Something that looks like a slot but is not one, such as a filter entry. It shows whatever the menu last synced, or
 * {@code ghost} faded while empty, and turns a left or right click into {@code press}. With {@link #onDrop} it also
 * accepts a stack dragged from a recipe viewer.
 */
public class GhostSlot extends CoreWidget implements GhostTarget {
    private final Supplier<ItemStack> shown;
    private final ItemStack ghost;
    private final Runnable press;
    private Consumer<ItemStack> drop;

    public GhostSlot(int x, int y, Supplier<ItemStack> shown, ItemStack ghost, Runnable press, Component name) {
        super(x, y, Panels.SLOT, Panels.SLOT, name);
        this.shown = shown;
        this.ghost = ghost;
        this.press = press;
    }

    /** Accepts stacks dragged from a recipe viewer; the consumer usually sends them to the server. */
    public GhostSlot onDrop(Consumer<ItemStack> consumer) {
        this.drop = consumer;
        return this;
    }

    @Override
    public Rect ghostArea() {
        return new Rect(getX(), getY(), width, height);
    }

    @Override
    public boolean acceptsGhost(ItemStack stack) {
        return drop != null && visible && active && !stack.isEmpty();
    }

    @Override
    public void acceptGhost(ItemStack stack) {
        if (acceptsGhost(stack)) {
            drop.accept(stack.copyWithCount(1));
        }
    }

    @Override
    protected void draw(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        int x = getX();
        int y = getY();
        boolean hovered = isMouseOver(mouseX, mouseY);
        canvas.fill(x + 1, y + 1, x + 17, y + 17, canvas.color(Color.SLOT));
        // A bar on top sets it apart from a real slot.
        canvas.fill(x + 1, y + 1, x + 17, y + 2, canvas.color(hovered ? Color.ACCENT : Color.TEXT_MUTED));
        ItemStack stack = shown.get();
        if (!stack.isEmpty()) {
            canvas.fakeItem(stack, x + 1, y + 1);
        } else if (!ghost.isEmpty()) {
            canvas.fakeItem(ghost, x + 1, y + 1);
            canvas.nextLayer();
            canvas.fill(x + 1, y + 1, x + 17, y + 17, 0xA0000000 | canvas.color(Color.SLOT) & 0xFFFFFF);
        }
        if (hovered) {
            canvas.nextLayer();
            canvas.fill(x + 1, y + 1, x + 17, y + 17, canvas.color(Color.HOVER));
        }
    }

    @Override
    protected boolean click(double x, double y, MouseKey key) {
        if (key == MouseKey.OTHER) {
            return false;
        }
        press.run();
        return true;
    }
}
