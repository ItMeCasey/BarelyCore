package com.itmecasey.barelycore.api.client.widget;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.CoreWidget;
import com.itmecasey.barelycore.api.client.MouseKey;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import net.minecraft.network.chat.Component;

/** The sixteen dye colors in two rows. The index is the dye's number: 0 is white, 15 is black. */
public class ColorPicker extends CoreWidget implements HoverInfo {
    private static final int CELL = 13;
    private static final int SWATCH = 12;
    private static final int COLUMNS = 8;
    private static final String[] NAMES = {"white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
            "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black"};
    private static final int[] COLORS = {0xFFF9FFFE, 0xFFF9801D, 0xFFC74EBD, 0xFF3AB3DA, 0xFFFED83D, 0xFF80C71F,
            0xFFF38BAA, 0xFF474F52, 0xFF9D9D97, 0xFF169C9C, 0xFF8932B8, 0xFF3C44AA, 0xFF835432, 0xFF5E7C16,
            0xFFB02E26, 0xFF1D1D21};

    private final IntSupplier selected;
    private final IntConsumer pick;

    public ColorPicker(int x, int y, IntSupplier selected, IntConsumer pick, Component name) {
        super(x, y, COLUMNS * CELL - 1, 2 * CELL - 1, name);
        this.selected = selected;
        this.pick = pick;
    }

    private int at(double x, double y) {
        if (!isMouseOver(x, y)) {
            return -1;
        }
        return (int) (y - getY()) / CELL * COLUMNS + (int) (x - getX()) / CELL;
    }

    @Override
    protected void draw(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        int hovered = at(mouseX, mouseY);
        for (int i = 0; i < COLORS.length; i++) {
            int x = getX() + i % COLUMNS * CELL;
            int y = getY() + i / COLUMNS * CELL;
            canvas.fill(x + 2, y + 2, x + SWATCH - 2, y + SWATCH - 2, COLORS[i]);
            if (i == hovered) {
                canvas.fill(x + 2, y + 2, x + SWATCH - 2, y + SWATCH - 2, canvas.color(Color.HOVER));
            }
            canvas.outline(x, y, SWATCH, SWATCH,
                    canvas.color(i == selected.getAsInt() ? Color.ACCENT : Color.BORDER));
        }
    }

    @Override
    protected boolean click(double x, double y, MouseKey key) {
        int index = at(x, y);
        if (index < 0 || key != MouseKey.LEFT) {
            return false;
        }
        pick.accept(index);
        return true;
    }

    @Override
    public List<Component> tooltip(int mouseX, int mouseY) {
        int index = at(mouseX, mouseY);
        return index < 0 ? List.of() : List.of(Component.translatable("color.minecraft." + NAMES[index]));
    }
}
