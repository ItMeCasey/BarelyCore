package com.itmecasey.barelycore.api.client.widget;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.CoreWidget;
import com.itmecasey.barelycore.api.gui.GuiMath;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import com.itmecasey.barelycore.internal.ThemeArt;
import java.util.List;
import net.minecraft.network.chat.Component;

/** A plain bar: it fills to the right when wider than tall, otherwise upwards. */
public class ProgressBar extends CoreWidget implements HoverInfo {
    private long progress;
    private long total;

    public ProgressBar(int x, int y, int width, int height, Component name) {
        super(x, y, width, height, name);
    }

    public void update(long progress, long total) {
        this.progress = progress;
        this.total = total;
    }

    @Override
    protected void draw(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        int x = getX();
        int y = getY();
        int across = width >= height ? GuiMath.filled(progress, total, width) : width;
        int up = width >= height ? height : GuiMath.filled(progress, total, height);
        if (ThemeArt.draw(canvas, x, y, width, height, "bar") && ThemeArt.piece(canvas, "bar_fill", x, y, width, height,
                0, height - up, across, up)) {
            return;
        }
        canvas.fill(x, y, x + width, y + height, canvas.color(Color.TRACK));
        if (width >= height) {
            int filled = GuiMath.filled(progress, total, width);
            canvas.fill(x, y, x + filled, y + height, canvas.color(Color.ACCENT));
        } else {
            int filled = GuiMath.filled(progress, total, height);
            canvas.fill(x, y + height - filled, x + width, y + height, canvas.color(Color.ACCENT));
        }
    }

    @Override
    public List<Component> tooltip(int mouseX, int mouseY) {
        if (!isMouseOver(mouseX, mouseY)) {
            return List.of();
        }
        long percent = Math.round(GuiMath.fraction(progress, total) * 100);
        return List.of(Component.literal(getMessage().getString() + ": " + percent + "%"));
    }
}
