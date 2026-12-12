package com.itmecasey.barelycore.api.client.widget;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.CoreWidget;
import com.itmecasey.barelycore.api.gui.GuiMath;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.material.Fluid;

/**
 * A vertical gauge for energy or a fluid: a framed bar with a tick every 10 percent, filling from the bottom with a
 * color or with the fluid's own sprite and tint. The tooltip is the name, the amount and the percentage.
 */
public class Gauge extends CoreWidget implements HoverInfo {
    private final String unit;
    private long amount;
    private long capacity = 1;
    private int color;
    private Fluid fluid;
    private Component name;

    /** @param unit the unit shown after the amounts, such as {@code FE} or {@code mB} */
    public Gauge(int x, int y, int width, int height, Component name, String unit) {
        super(x, y, width, height, name);
        this.name = name;
        this.unit = unit;
    }

    /** Fills with a solid color (ARGB). */
    public void update(long amount, long capacity, int color) {
        this.fluid = null;
        this.color = color;
        this.amount = amount;
        this.capacity = capacity;
    }

    /** Fills with a fluid's sprite; {@code fluidName} is what the tooltip calls it. */
    public void update(long amount, long capacity, Fluid fluid, Component fluidName) {
        this.fluid = fluid;
        this.name = fluidName;
        this.amount = amount;
        this.capacity = capacity;
    }

    @Override
    protected void draw(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        int x = getX();
        int y = getY();
        canvas.fill(x, y, x + width, y + height, canvas.color(Color.GAUGE_FRAME));
        int innerX = x + 1;
        int innerY = y + 1;
        int innerWidth = width - 2;
        int innerHeight = height - 2;
        canvas.fill(innerX, innerY, innerX + innerWidth, innerY + innerHeight, canvas.color(Color.GAUGE_GLASS));

        int filled = GuiMath.filled(amount, capacity, innerHeight);
        if (filled > 0) {
            if (fluid != null) {
                canvas.fluid(fluid, innerX, innerY + innerHeight - filled, innerWidth, filled);
            } else {
                canvas.fill(innerX, innerY + innerHeight - filled, innerX + innerWidth, innerY + innerHeight, color);
            }
            canvas.nextLayer();
        }

        for (int tenth = 1; tenth < 10; tenth++) {
            int tickY = innerY + innerHeight - innerHeight * tenth / 10;
            int length = tenth == 5 ? 6 : 3;
            canvas.fill(innerX, tickY, innerX + Math.min(length, innerWidth), tickY + 1, canvas.color(Color.GAUGE_TICK));
        }
    }

    @Override
    public List<Component> tooltip(int mouseX, int mouseY) {
        if (!isMouseOver(mouseX, mouseY)) {
            return List.of();
        }
        List<Component> lines = new ArrayList<>();
        lines.add(fluid != null && amount <= 0 ? Component.translatable("gui.barelycore.gauge.empty") : name);
        lines.add(Component.translatable("gui.barelycore.gauge.amount", format(amount), format(capacity), unit));
        lines.add(Component.translatable("gui.barelycore.progress.percent",
                (int) Math.round(GuiMath.fraction(amount, capacity) * 100.0)));
        return lines;
    }

    private static String format(long value) {
        return String.format(Locale.US, "%,d", value);
    }
}
