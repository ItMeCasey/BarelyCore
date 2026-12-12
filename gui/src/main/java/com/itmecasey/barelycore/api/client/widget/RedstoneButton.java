package com.itmecasey.barelycore.api.client.widget;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.CoreButton;
import com.itmecasey.barelycore.api.client.Panels;
import com.itmecasey.barelycore.api.gui.Glyph;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import java.util.function.IntSupplier;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;

/** The redstone mode button: ignore the signal, run with it, or run without it. */
public class RedstoneButton extends CoreButton {
    public static final int IGNORED = 0;
    public static final int WITH_SIGNAL = 1;
    public static final int WITHOUT_SIGNAL = 2;

    private final IntSupplier mode;
    private final Runnable press;
    private int named = -1;

    public RedstoneButton(int x, int y, int size, IntSupplier mode, Runnable press) {
        super(x, y, size, size, Component.translatable("gui.barelycore.redstone.0"));
        this.mode = mode;
        this.press = press;
        name();
    }

    private void name() {
        int now = Math.floorMod(mode.getAsInt(), 3);
        if (now != named) {
            named = now;
            setMessage(Component.translatable("gui.barelycore.redstone." + now));
            setTooltip(Tooltip.create(getMessage()));
        }
    }

    @Override
    protected void press() {
        press.run();
    }

    @Override
    protected void draw(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        name();
        int x = getX();
        int y = getY();
        Panels.button(canvas, x, y, width, height, isHovered(), false);
        int color = switch (named) {
            case WITH_SIGNAL -> 0xFFFF4A3D;
            case WITHOUT_SIGNAL -> 0xFF9C3A36;
            default -> canvas.color(Color.TEXT_MUTED);
        };
        canvas.glyphIn(Glyph.REDSTONE, x, y, width, height, color);
    }
}
