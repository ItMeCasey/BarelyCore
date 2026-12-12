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
 * A small square button: a {@linkplain #colored colored} one that is only its color, or a {@linkplain #plain plain} one
 * with a glyph. The selected one gets an accent border. Its name is the tooltip.
 */
public class GlyphButton extends CoreButton {
    /** The usual side: a glyph with two pixels around it. */
    public static final int SIZE = 12;

    /** The glyph of a plain button, or null for a colored one. */
    private final Glyph glyph;
    private final int fill;
    private final BooleanSupplier selected;
    private final Runnable press;

    private GlyphButton(int x, int y, int size, Glyph glyph, int fill, BooleanSupplier selected, Runnable press,
                        Component name) {
        super(x, y, size, size, name);
        this.glyph = glyph;
        this.fill = fill;
        this.selected = selected;
        this.press = press;
        setTooltip(Tooltip.create(name));
    }

    public static GlyphButton colored(int x, int y, int size, int color, BooleanSupplier selected, Runnable press,
                                      Component name) {
        return new GlyphButton(x, y, size, null, color, selected, press, name);
    }

    public static GlyphButton plain(int x, int y, int size, Glyph glyph, BooleanSupplier selected, Runnable press,
                                    Component name) {
        return new GlyphButton(x, y, size, glyph, 0, selected, press, name);
    }

    @Override
    protected void press() {
        press.run();
    }

    @Override
    protected void draw(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        int x = getX();
        int y = getY();
        boolean on = selected.getAsBoolean();
        if (glyph == null) {
            Panels.face(canvas, x, y, width, height, fill, isHovered(), on);
        } else {
            Panels.button(canvas, x, y, width, height, isHovered(), on);
            canvas.glyphIn(glyph, x, y, width, height, canvas.color(on ? Color.ACCENT : Color.TEXT));
        }
    }
}
