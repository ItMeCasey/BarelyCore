package com.itmecasey.barelycore.api.client.widget;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.MouseKey;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import com.itmecasey.barelycore.internal.FieldWidget;
import java.util.Locale;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import net.minecraft.network.chat.Component;

/**
 * Any color: a hue and saturation wheel, a brightness slider beside it, and a swatch with a hex field under them.
 * {@code size} is the diameter of the wheel; the widget is {@link #widthFor} by {@link #heightFor}, 64 to 96 reads well.
 *
 * <p>Colors are {@code 0xRRGGBB}; alpha in the supplied value is ignored. {@code onPick} is called once when a click or
 * drag is let go, and when six hex digits have been typed, never while dragging, so it can send a packet. The picked
 * color stays shown until {@code rgb} returns something new.
 */
public class ColorWheel extends FieldWidget {
    private static final int GAP = 4;
    private static final int SLIDER = 10;
    private static final int ROW = 14;
    private static final int TEXTURE = 256;

    private static final int NONE = 0;
    private static final int ON_WHEEL = 1;
    private static final int ON_SLIDER = 2;

    private final int size;
    private final IntSupplier rgb;
    private final IntConsumer onPick;
    private int held = NONE;
    private float hue;
    private float saturation;
    private float brightness;
    private int shown;
    private int supplied;

    public ColorWheel(int x, int y, int size, IntSupplier rgb, IntConsumer onPick, Component label) {
        super(x, y, widthFor(size), heightFor(size), label);
        this.size = size;
        this.rgb = rgb;
        this.onPick = onPick;
        supplied = rgb.getAsInt() & 0xFFFFFF;
        show(supplied);
        makeField(SLIDER + GAP + size - ROW - 2, label, this::typed);
        field().setMaxLength(7);
        writeField();
    }

    /** The width of a wheel of the given size, slider included. */
    public static int widthFor(int size) {
        return size + GAP + SLIDER;
    }

    /** The height of a wheel of the given size, hex field included. */
    public static int heightFor(int size) {
        return size + GAP + ROW;
    }

    @Override
    protected int fieldLeft() {
        return getX() + ROW + 2;
    }

    @Override
    protected int fieldTop() {
        return getY() + size + GAP;
    }

    private void show(int color) {
        shown = color;
        int r = color >> 16 & 0xFF;
        int g = color >> 8 & 0xFF;
        int b = color & 0xFF;
        int max = Math.max(r, Math.max(g, b));
        int span = max - Math.min(r, Math.min(g, b));
        brightness = max / 255F;
        saturation = max == 0 ? 0 : (float) span / max;
        if (span == 0) {
            return;
        }
        float sixth;
        if (max == r) {
            sixth = (float) (g - b) / span;
        } else if (max == g) {
            sixth = 2 + (float) (b - r) / span;
        } else {
            sixth = 4 + (float) (r - g) / span;
        }
        hue = (sixth / 6 + 1) % 1;
    }

    private static int mix(float hue, float saturation, float brightness) {
        return channel(5, hue, saturation, brightness) << 16 | channel(3, hue, saturation, brightness) << 8
                | channel(1, hue, saturation, brightness);
    }

    private static int channel(int offset, float hue, float saturation, float brightness) {
        float k = (offset + hue * 6) % 6;
        float part = Math.max(0, Math.min(1, Math.min(k, 4 - k)));
        return Math.round(255 * brightness * (1 - saturation * part));
    }

    private void writeField() {
        String text = String.format(Locale.ROOT, "#%06X", shown);
        setFieldText(text);
    }

    private void typed(String text) {
        String digits = text.startsWith("#") ? text.substring(1) : text;
        if (!digits.matches("[0-9a-fA-F]{6}")) {
            return;
        }
        int color = Integer.parseInt(digits, 16);
        if (color != shown) {
            show(color);
            onPick.accept(color);
        }
    }

    private void sync() {
        int now = rgb.getAsInt() & 0xFFFFFF;
        if (now != supplied && held == NONE) {
            supplied = now;
            if (now != shown) {
                show(now);
                writeField();
            }
        }
    }

    @Override
    protected void draw(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        sync();
        int x = getX();
        int y = getY();
        int color = held == NONE ? shown : mix(hue, saturation, brightness);
        int level = Math.round(brightness * 255);
        canvas.image("barelycore", "textures/gui/color_wheel.png", x, y, size, size, TEXTURE,
                0xFF000000 | level << 16 | level << 8 | level);
        double radius = size / 2.0;
        double angle = hue * Math.PI * 2;
        int markX = x + (int) Math.floor(radius + Math.cos(angle) * saturation * (radius - 1));
        int markY = y + (int) Math.floor(radius - Math.sin(angle) * saturation * (radius - 1));
        canvas.outline(markX - 2, markY - 2, 5, 5, 0xFF000000);
        canvas.outline(markX - 1, markY - 1, 3, 3, 0xFFFFFFFF);

        int sliderX = x + size + GAP;
        canvas.outline(sliderX, y, SLIDER, size, canvas.color(Color.BORDER));
        int rows = size - 2;
        for (int row = 0; row < rows; row++) {
            canvas.fill(sliderX + 1, y + 1 + row, sliderX + SLIDER - 1, y + 2 + row,
                    0xFF000000 | mix(hue, saturation, 1 - (float) row / (rows - 1)));
        }
        int knob = y + 1 + Math.round((1 - brightness) * (rows - 1));
        canvas.outline(sliderX - 1, knob - 2, SLIDER + 2, 5, 0xFF000000);
        canvas.outline(sliderX, knob - 1, SLIDER, 3, 0xFFFFFFFF);

        int rowY = fieldTop();
        canvas.fill(x + 1, rowY + 1, x + ROW - 1, rowY + ROW - 1, 0xFF000000 | color);
        canvas.outline(x, rowY, ROW, ROW, canvas.color(Color.BORDER));
    }

    @Override
    protected boolean click(double x, double y, MouseKey key) {
        if (key != MouseKey.LEFT || y >= getY() + size) {
            return false;
        }
        double radius = size / 2.0;
        if (x >= getX() + size + GAP / 2.0) {
            held = ON_SLIDER;
        } else if (Math.hypot(x - getX() - radius, y - getY() - radius) <= radius + 1) {
            held = ON_WHEEL;
        } else {
            return false;
        }
        drag(x, y);
        return true;
    }

    @Override
    protected void drag(double x, double y) {
        if (held == ON_WHEEL) {
            double radius = size / 2.0;
            double dx = x - getX() - radius;
            double dy = getY() + radius - y;
            saturation = (float) Math.min(1, Math.hypot(dx, dy) / (radius - 1));
            hue = (float) ((Math.atan2(dy, dx) / (Math.PI * 2) + 1) % 1);
        } else if (held == ON_SLIDER) {
            brightness = (float) Math.max(0, Math.min(1, 1 - (y - getY() - 1) / (size - 3)));
        }
    }

    @Override
    protected void release() {
        if (held == NONE) {
            return;
        }
        held = NONE;
        int color = mix(hue, saturation, brightness);
        boolean changed = color != shown;
        // The hue and saturation stay as dragged; reading them back from the color would lose them at black and white.
        shown = color;
        writeField();
        if (changed) {
            onPick.accept(color);
        }
    }
}
