package com.itmecasey.barelycore.api.client.widget;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.CoreWidget;
import com.itmecasey.barelycore.api.gui.GuiMath;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import com.itmecasey.barelycore.internal.ThemeArt;
import com.itmecasey.barelycore.internal.ThemeMotion;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;

/** A progress arrow drawn from fills. Hovering shows the percentage and the seconds left. */
public class ProgressArrow extends CoreWidget implements HoverInfo {
    private static final int TICKS_PER_SECOND = 20;

    private final int fill;
    private int progress;
    private int total;
    private double last;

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
        double part = GuiMath.fraction(progress, total);
        // It starts over after being nearly full, or empties when the machine stops there.
        ThemeMotion.progress(part, getX() + width, getY() + height / 2, last > 0.9 && part < 0.5);
        last = part;
        if (fill == 0 && ThemeArt.draw(canvas, getX(), getY(), width, height, "arrow")
                && ThemeArt.piece(canvas, "arrow_fill", getX(), getY(), width, height, 0, 0, filled, height)) {
            return;
        }
        int done = fill == 0 ? canvas.color(Color.ACCENT) : fill;
        int half = height / 2;
        int thickness = 4;
        // A row of chevrons that light up from left to right.
        for (int start = 0; start + half - 1 + thickness <= width; start += thickness + 3) {
            for (int row = 0; row < 2 * half; row++) {
                int depth = row < half ? row : 2 * half - 1 - row;
                int left = start + depth;
                int right = left + thickness;
                int split = Math.max(left, Math.min(right, filled));
                int y = getY() + row;
                canvas.fill(getX() + left, y, getX() + split, y + 1, done);
                canvas.fill(getX() + split, y, getX() + right, y + 1, canvas.color(Color.TRACK));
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
