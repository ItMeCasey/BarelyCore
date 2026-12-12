package com.itmecasey.barelycore.api.client.widget;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.CoreButton;
import com.itmecasey.barelycore.api.client.Panels;
import com.itmecasey.barelycore.api.gui.Glyph;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import java.util.function.BooleanSupplier;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;

/**
 * A square button that shows a glyph instead of a label: either a {@linkplain #colored colored} box with a white glyph
 * or a {@linkplain #raised raised} panel box with a text-colored glyph. The selected one gets an outline. Its name is the
 * tooltip.
 */
public class GlyphButton extends CoreButton {
    private final Glyph glyph;
    /** The box color for a colored button, or 0 for a raised one. */
    private final int fill;
    private final int outline;
    private final BooleanSupplier selected;
    private final Runnable press;

    private GlyphButton(int x, int y, int size, Glyph glyph, int fill, int outline, BooleanSupplier selected,
                        Runnable press, Component name) {
        super(x, y, size, size, name);
        this.glyph = glyph;
        this.fill = fill;
        this.outline = outline;
        this.selected = selected;
        this.press = press;
        setTooltip(Tooltip.create(name));
    }

    public static GlyphButton colored(int x, int y, int size, Glyph glyph, int color, BooleanSupplier selected,
                                      Runnable press, Component name) {
        return new GlyphButton(x, y, size, glyph, color, 0xFFFFFFFF, selected, press, name);
    }

    public static GlyphButton raised(int x, int y, int size, Glyph glyph, int accent, BooleanSupplier selected,
                                     Runnable press, Component name) {
        return new GlyphButton(x, y, size, glyph, 0, accent, selected, press, name);
    }

    @Override
    protected void press() {
        press.run();
    }

    @Override
    protected void draw(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        int x = getX();
        int y = getY();
        if (fill != 0) {
            Panels.bevelBox(canvas, x, y, width, fill);
        } else {
            Panels.raised(canvas, x, y, width, height);
        }
        if (isHovered()) {
            canvas.fill(x + 2, y + 2, x + width - 2, y + height - 2, canvas.color(Color.HOVER));
        }
        canvas.glyphIn(glyph, x, y, width, height, fill != 0 ? 0xFFFFFFFF : canvas.color(Color.TEXT));
        if (selected.getAsBoolean()) {
            canvas.outline(x - 1, y - 1, width + 2, height + 2, outline);
            canvas.outline(x - 2, y - 2, width + 4, height + 4, canvas.color(Color.EDGE));
        }
    }
}
