package com.itmecasey.barelycore.api.client.widget;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.CoreButton;
import com.itmecasey.barelycore.api.client.Panels;
import com.itmecasey.barelycore.api.client.Themes;
import com.itmecasey.barelycore.api.gui.GuiMath;
import com.itmecasey.barelycore.api.layout.Rect;
import com.itmecasey.barelycore.internal.AppearanceStore;
import java.util.List;
import net.minecraft.client.gui.components.Tooltip;

/**
 * The mode button: cycles light, medium and dark. It shows a pixelated gradient from light at the top left to dark at
 * the bottom right, in a box, and is named after the current theme.
 */
public class ThemeButton extends CoreButton implements ExtraArea {
    /** Side of one square of the gradient. */
    private static final int PIXEL = 2;

    public ThemeButton(int x, int y, int size) {
        super(x, y, size, size, Themes.name(Themes.current()));
        setTooltip(Tooltip.create(getMessage()));
        // The vanilla style has no color modes.
        visible = !AppearanceStore.get().vanilla();
    }

    @Override
    public List<Rect> areas() {
        return visible ? List.of(new Rect(getX(), getY(), width, height)) : List.of();
    }

    @Override
    protected void press() {
        Themes.cycle();
        setMessage(Themes.name(Themes.current()));
        setTooltip(Tooltip.create(getMessage()));
    }

    @Override
    protected void draw(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        int x = getX();
        int y = getY();
        Panels.button(canvas, x, y, width, height, false, isHovered());
        int cells = (width - 4) / PIXEL;
        int left = x + (width - cells * PIXEL) / 2;
        int top = y + (height - cells * PIXEL) / 2;
        int steps = Math.max(1, 2 * cells - 2);
        for (int row = 0; row < cells; row++) {
            for (int column = 0; column < cells; column++) {
                int color = GuiMath.mix(0xFFFFFFFF, 0xFF101018, (row + column) / (double) steps);
                canvas.fill(left + column * PIXEL, top + row * PIXEL, left + (column + 1) * PIXEL,
                        top + (row + 1) * PIXEL, color);
            }
        }
    }
}
