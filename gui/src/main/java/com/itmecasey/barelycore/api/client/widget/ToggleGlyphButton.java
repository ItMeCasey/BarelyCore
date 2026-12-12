package com.itmecasey.barelycore.api.client.widget;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.CoreButton;
import com.itmecasey.barelycore.api.client.Panels;
import com.itmecasey.barelycore.api.gui.Glyph;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import java.util.function.BooleanSupplier;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;

/** A raised glyph button for a two-state setting. It shows the current state's glyph and names it in the tooltip. */
public class ToggleGlyphButton extends CoreButton {
    private final BooleanSupplier on;
    private final Glyph onGlyph;
    private final Glyph offGlyph;
    private final Component onName;
    private final Component offName;
    private final Tooltip onTooltip;
    private final Tooltip offTooltip;
    private final Runnable press;
    /** The state the tooltip was last set for. */
    private boolean shownOn;

    public ToggleGlyphButton(int x, int y, int size, BooleanSupplier on, Glyph onGlyph, Glyph offGlyph,
                             Component onName, Component offName, Runnable press) {
        super(x, y, size, size, onName);
        this.on = on;
        this.onGlyph = onGlyph;
        this.offGlyph = offGlyph;
        this.onName = onName;
        this.offName = offName;
        this.onTooltip = Tooltip.create(onName);
        this.offTooltip = Tooltip.create(offName);
        this.press = press;
        show(on.getAsBoolean());
    }

    private void show(boolean state) {
        shownOn = state;
        setTooltip(state ? onTooltip : offTooltip);
        setMessage(state ? onName : offName);
    }

    @Override
    protected void press() {
        press.run();
    }

    @Override
    protected void draw(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        boolean state = on.getAsBoolean();
        if (state != shownOn) {
            show(state);
        }
        int x = getX();
        int y = getY();
        Panels.raised(canvas, x, y, width, height);
        if (isHovered()) {
            canvas.fill(x + 2, y + 2, x + width - 2, y + height - 2, canvas.color(Color.HOVER));
        }
        canvas.glyphIn(state ? onGlyph : offGlyph, x, y, width, height, canvas.color(Color.TEXT));
    }
}
