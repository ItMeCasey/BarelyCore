package com.itmecasey.barelycore.api.client.widget;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.CoreWidget;
import com.itmecasey.barelycore.api.client.Panels;
import com.itmecasey.barelycore.api.layout.Rect;
import com.itmecasey.barelycore.api.layout.UpgradeStripLayout;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import java.util.List;
import java.util.function.IntPredicate;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * The strip of upgrade slots on a screen's right edge. It draws the frames, with a faded item in each empty one; the
 * slots themselves belong to the menu, placed one pixel inside {@link UpgradeStripLayout#slot}. Add it with
 * {@code addRenderableOnly} and pass {@link #area()} to the screen's extra areas.
 */
public class UpgradeStrip extends CoreWidget {
    private final UpgradeStripLayout layout;
    private int panelLeft;
    private int panelTop;
    private final IntPredicate filled;
    private final List<ItemStack> ghosts;

    public UpgradeStrip(int panelLeft, int panelTop, UpgradeStripLayout layout, IntPredicate filled,
                        List<ItemStack> ghosts) {
        super(panelLeft + layout.bounds().x(), panelTop + layout.bounds().y(), layout.bounds().width(),
                layout.bounds().height(), Component.translatable("gui.barelycore.upgrades"));
        this.layout = layout;
        this.panelLeft = panelLeft;
        this.panelTop = panelTop;
        this.filled = filled;
        this.ghosts = List.copyOf(ghosts);
    }

    @Override
    public void setX(int x) {
        panelLeft += x - getX();
        super.setX(x);
    }

    @Override
    public void setY(int y) {
        panelTop += y - getY();
        super.setY(y);
    }

    public Rect area() {
        return layout.bounds().move(panelLeft, panelTop);
    }

    @Override
    protected void draw(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        Panels.panel(canvas, getX(), getY(), width, height);
        for (int i = 0; i < layout.slotCount(); i++) {
            Rect frame = layout.slot(i).move(panelLeft, panelTop);
            Panels.slot(canvas, frame.x(), frame.y());
            if (!filled.test(i) && !ghosts.isEmpty()) {
                canvas.fakeItem(ghosts.get(i % ghosts.size()), frame.x() + 1, frame.y() + 1);
                canvas.nextLayer();
                canvas.fill(frame.x() + 1, frame.y() + 1, frame.x() + 17, frame.y() + 17,
                        0xA0000000 | canvas.color(Color.SLOT) & 0xFFFFFF);
            }
        }
    }
}
