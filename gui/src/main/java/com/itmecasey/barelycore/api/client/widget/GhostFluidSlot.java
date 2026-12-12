package com.itmecasey.barelycore.api.client.widget;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.CoreWidget;
import com.itmecasey.barelycore.api.client.MouseKey;
import com.itmecasey.barelycore.api.client.Panels;
import com.itmecasey.barelycore.api.client.screen.GhostTarget;
import com.itmecasey.barelycore.api.layout.Rect;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/**
 * A fluid filter. A click runs {@code press} (the server can read the carried bucket), and with {@link #onDrop} it also
 * accepts a fluid dragged from a recipe viewer.
 */
public class GhostFluidSlot extends CoreWidget implements GhostTarget, HoverInfo {
    private final Supplier<Fluid> shown;
    private final Runnable press;
    private Consumer<Fluid> drop;

    public GhostFluidSlot(int x, int y, Supplier<Fluid> shown, Runnable press, Component name) {
        super(x, y, Panels.SLOT, Panels.SLOT, name);
        this.shown = shown;
        this.press = press;
    }

    public GhostFluidSlot onDrop(Consumer<Fluid> consumer) {
        this.drop = consumer;
        return this;
    }

    @Override
    public Rect ghostArea() {
        return new Rect(getX(), getY(), width, height);
    }

    @Override
    public boolean acceptsGhost(ItemStack stack) {
        return false;
    }

    @Override
    public void acceptGhost(ItemStack stack) {
    }

    @Override
    public boolean acceptsFluid(Fluid fluid) {
        return drop != null && visible && active && fluid != Fluids.EMPTY;
    }

    @Override
    public void acceptFluid(Fluid fluid) {
        if (acceptsFluid(fluid)) {
            drop.accept(fluid);
        }
    }

    @Override
    protected void draw(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        int x = getX();
        int y = getY();
        boolean hovered = isMouseOver(mouseX, mouseY);
        canvas.fill(x + 1, y + 1, x + 17, y + 17, canvas.color(Color.SLOT));
        Fluid fluid = shown.get();
        if (fluid != Fluids.EMPTY) {
            canvas.fluid(fluid, x + 1, y + 1, 16, 16);
        }
        canvas.fill(x + 1, y + 1, x + 17, y + 2, canvas.color(hovered ? Color.ACCENT : Color.TEXT_MUTED));
        if (hovered) {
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

    @Override
    public List<Component> tooltip(int mouseX, int mouseY) {
        Fluid fluid = shown.get();
        if (!isMouseOver(mouseX, mouseY) || fluid == Fluids.EMPTY) {
            return List.of();
        }
        return List.of(fluid.defaultFluidState().createLegacyBlock().getBlock().getName());
    }
}
