package com.itmecasey.barelycore.api.client.widget;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.CoreButton;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** A small control with its name to the right; a click on either presses it. */
public abstract class LabeledToggle extends CoreButton {
    public static final int HEIGHT = 12;
    private static final int GAP = 3;

    private final int control;
    private final BooleanSupplier on;
    private final Runnable press;

    LabeledToggle(int x, int y, int control, BooleanSupplier on, Runnable press, Component name) {
        super(x, y, control + GAP + Minecraft.getInstance().font.width(name), HEIGHT, name);
        this.control = control;
        this.on = on;
        this.press = press;
    }

    @Override
    protected void press() {
        press.run();
    }

    /** Draws the control, {@code control} wide and {@link #HEIGHT} high. */
    protected abstract void drawControl(Canvas canvas, int x, int y, boolean on, boolean hovered);

    @Override
    protected void draw(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        drawControl(canvas, getX(), getY(), on.getAsBoolean(), isHovered());
        canvas.text(getMessage(), getX() + control + GAP, getY() + 2, canvas.color(Color.TEXT));
    }
}
