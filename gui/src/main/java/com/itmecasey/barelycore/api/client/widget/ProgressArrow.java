package com.itmecasey.barelycore.api.client.widget;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.CoreWidget;
import com.itmecasey.barelycore.api.gui.GuiMath;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;

/** A progress arrow drawn from fills. Hovering shows the percentage and the seconds left. */
public class ProgressArrow extends CoreWidget implements HoverInfo {
    private static final int TICKS_PER_SECOND = 20;

    private final int fill;
    private int progress;
    private int total;

    /** An arrow filled with {@code fillColor} (ARGB); 0 uses the theme's accent. */
    public ProgressArrow(int x, int y, int width, int height, int fillColor) {
        super(x, y, width, height, Component.translatable("gui.barelycore.progress.name"));
        this.fill = fillColor;
    }

    public void update(int progress, int total) {
        this.progress = progress;
        this.total = total;
    }

    @Override
    protected void draw(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        int filled = (int) Math.round(GuiMath.fraction(progress, total) * width);
        int done = fill == 0 ? canvas.color(Color.ACCENT) : fill;
        for (int column = 0; column < width; column++) {
            int half = GuiMath.arrowHalfHeight(column, width, height);
            int x = getX() + column;
            int top = getY() + height / 2 - half;
            int bottom = getY() + height / 2 + half;
            canvas.fill(x, top, x + 1, bottom, column < filled ? done : canvas.color(Color.TRACK));
            if (column >= filled) {
                canvas.fill(x, top, x + 1, top + 1, canvas.color(Color.TRACK_EDGE));
                canvas.fill(x, bottom - 1, x + 1, bottom, canvas.color(Color.TRACK_EDGE));
            }
        }
    }

    @Override
    public List<Component> tooltip(int mouseX, int mouseY) {
        if (!isMouseOver(mouseX, mouseY) || total <= 0) {
            return List.of();
        }
        int percent = (int) Math.round(GuiMath.fraction(progress, total) * 100.0);
        String seconds = String.format(Locale.US, "%.1f", Math.max(0, total - progress) / (double) TICKS_PER_SECOND);
        return List.of(Component.translatable("gui.barelycore.progress.percent", percent),
                Component.translatable("gui.barelycore.progress.left", seconds));
    }
}
