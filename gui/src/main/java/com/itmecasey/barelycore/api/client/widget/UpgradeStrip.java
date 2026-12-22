package com.itmecasey.barelycore.api.client.widget;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.CoreWidget;
import com.itmecasey.barelycore.api.client.Panels;
import com.itmecasey.barelycore.api.layout.Rect;
import com.itmecasey.barelycore.api.layout.UpgradeStripLayout;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;
import java.util.function.IntPredicate;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * The strip of upgrade slots on a screen's right edge. It draws the frames, with a faded item in each empty one; the
 * slots themselves belong to the menu, placed one pixel inside {@link UpgradeStripLayout#slot}.
 *
 * <p>Made with the lists of what fits, a slot's tooltip names those items, with the one in the slot first. Add that
 * one with {@code addRenderableWidget}; nothing else is needed. The older form has no tooltips: add it with
 * {@code addRenderableOnly} and pass {@link #area()} to the screen's extra areas.
 */
public class UpgradeStrip extends CoreWidget implements HoverInfo, ExtraArea {
    private final UpgradeStripLayout layout;
    private int panelLeft;
    private int panelTop;
    private final IntPredicate filled;
    private final List<ItemStack> ghosts;
    private final IntFunction<ItemStack> held;
    private final IntFunction<List<ItemStack>> fits;

    /**
     * @param held what is in a slot
     * @param fits what a slot accepts; give the menu's slot the same list, so the two cannot disagree
     */
    public UpgradeStrip(int panelLeft, int panelTop, UpgradeStripLayout layout, IntFunction<ItemStack> held,
                        IntFunction<List<ItemStack>> fits) {
        this(panelLeft, panelTop, layout, slot -> !held.apply(slot).isEmpty(), List.of(), held, fits);
    }

    public UpgradeStrip(int panelLeft, int panelTop, UpgradeStripLayout layout, IntPredicate filled,
                        List<ItemStack> ghosts) {
        this(panelLeft, panelTop, layout, filled, ghosts, slot -> ItemStack.EMPTY, null);
    }

    private UpgradeStrip(int panelLeft, int panelTop, UpgradeStripLayout layout, IntPredicate filled,
                         List<ItemStack> ghosts, IntFunction<ItemStack> held, IntFunction<List<ItemStack>> fits) {
        super(panelLeft + layout.bounds().x(), panelTop + layout.bounds().y(), layout.bounds().width(),
                layout.bounds().height(), Component.translatable("gui.barelycore.upgrades"));
        this.layout = layout;
        this.panelLeft = panelLeft;
        this.panelTop = panelTop;
        this.filled = filled;
        this.ghosts = List.copyOf(ghosts);
        this.held = held;
        this.fits = fits;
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
    public List<Rect> areas() {
        return visible ? List.of(area()) : List.of();
    }

    /** Never, so a click reaches the menu's slot. */
    @Override
    public boolean isMouseOver(double x, double y) {
        return false;
    }

    @Override
    public boolean replacesSlotTooltip() {
        return fits != null;
    }

    @Override
    public List<Component> tooltip(int mouseX, int mouseY) {
        if (fits == null || !visible) {
            return List.of();
        }
        for (int i = 0; i < layout.slotCount(); i++) {
            if (layout.slot(i).move(panelLeft, panelTop).contains(mouseX, mouseY)) {
                return names(held.apply(i), fits.apply(i));
            }
        }
        return List.of();
    }

    private static List<Component> names(ItemStack in, List<ItemStack> fitting) {
        List<Component> lines = new ArrayList<>();
        if (!in.isEmpty()) {
            lines.add(in.getHoverName());
        }
        for (ItemStack stack : fitting) {
            if (in.isEmpty() || stack.getItem() != in.getItem()) {
                lines.add(Component.empty().append(stack.getHoverName()).withStyle(ChatFormatting.GRAY));
            }
        }
        return lines;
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
