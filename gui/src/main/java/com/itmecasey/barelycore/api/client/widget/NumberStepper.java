package com.itmecasey.barelycore.api.client.widget;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.CoreWidget;
import com.itmecasey.barelycore.api.client.MouseKey;
import com.itmecasey.barelycore.api.client.Panels;
import com.itmecasey.barelycore.api.gui.Glyph;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import net.minecraft.network.chat.Component;

/** Minus, a number, plus. The wheel steps it too. */
public class NumberStepper extends CoreWidget {
    public static final int HEIGHT = 12;

    private final int min;
    private final int max;
    private final IntSupplier value;
    private final IntConsumer set;

    public NumberStepper(int x, int y, int width, int min, int max, IntSupplier value, IntConsumer set,
                         Component name) {
        super(x, y, width, HEIGHT, name);
        this.min = min;
        this.max = max;
        this.value = value;
        this.set = set;
    }

    private void step(int by) {
        set.accept(Math.max(min, Math.min(max, value.getAsInt() + by)));
    }

    @Override
    protected void draw(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        int x = getX();
        int y = getY();
        int plus = x + width - HEIGHT;
        boolean over = isMouseOver(mouseX, mouseY);
        Panels.button(canvas, x, y, HEIGHT, HEIGHT, over && mouseX < x + HEIGHT, false);
        canvas.glyphIn(Glyph.MINUS, x, y, HEIGHT, HEIGHT, canvas.color(Color.TEXT));
        Panels.button(canvas, plus, y, HEIGHT, HEIGHT, over && mouseX >= plus, false);
        canvas.glyphIn(Glyph.PLUS, plus, y, HEIGHT, HEIGHT, canvas.color(Color.TEXT));
        canvas.fill(x + HEIGHT + 1, y, plus - 1, y + HEIGHT, canvas.color(Color.SLOT));
        Component number = Component.literal(Integer.toString(value.getAsInt()));
        canvas.text(number, x + (width - canvas.textWidth(number) + 1) / 2, y + 2, canvas.color(Color.TEXT));
    }

    @Override
    protected boolean click(double x, double y, MouseKey key) {
        if (key != MouseKey.LEFT) {
            return false;
        }
        if (x < getX() + HEIGHT) {
            step(-1);
        } else if (x >= getX() + width - HEIGHT) {
            step(1);
        }
        return true;
    }

    @Override
    protected boolean scroll(double amount) {
        step((int) Math.signum(amount));
        return true;
    }
}
