package com.itmecasey.barelycore.dev;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.TextField;
import com.itmecasey.barelycore.api.client.widget.GlyphButton;
import com.itmecasey.barelycore.api.client.widget.PopupWindow;
import com.itmecasey.barelycore.api.client.widget.ScrollList;
import com.itmecasey.barelycore.api.client.widget.SideConfig;
import com.itmecasey.barelycore.api.client.widget.SidePanel;
import com.itmecasey.barelycore.api.client.widget.TextButton;
import com.itmecasey.barelycore.api.client.widget.UpgradeStrip;
import com.itmecasey.barelycore.api.gui.Glyph;
import com.itmecasey.barelycore.api.layout.UpgradeStripLayout;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Development-only: an upgrade strip that says what fits, a settings window with only the sides, a window over it all. */
final class ShowcaseWindow extends ShowcaseBase {
    static final int WIDTH = 176;
    static final UpgradeStripLayout STRIP = UpgradeStripLayout.beside(WIDTH, 4);
    private static final List<ItemStack> FITS = List.of(new ItemStack(Items.SUGAR), new ItemStack(Items.BUCKET),
            new ItemStack(Items.ENDER_PEARL));

    final ShowcaseScreen.Faces faces = new ShowcaseScreen.Faces();
    UpgradeStrip strip;
    SidePanel sidePanel;
    TextButton opener;
    Preview preview;
    int closed;

    ShowcaseWindow(Inventory inventory) {
        super(new Upgrades(), inventory, Component.literal("Interface"), WIDTH, 120);
    }

    @Override
    protected SidePanel.Content settings() {
        return new SideConfig((SideConfig.Sides) faces);
    }

    @Override
    protected int rightExtra() {
        return STRIP.right() - WIDTH;
    }

    @Override
    protected void initWidgets() {
        strip = addRenderableWidget(new UpgradeStrip(panelLeft(), panelTop(), STRIP, i -> menu.slots.get(i).getItem(),
                i -> FITS));
        var button = STRIP.button();
        addRenderableWidget(GlyphButton.plain(panelLeft() + button.x(), panelTop() + button.y(), button.width(),
                Glyph.ANVIL, () -> false, () -> { }, Component.literal("Anvil")));
        preview = addRenderableWidget(new Preview());
        opener = addRenderableWidget(new TextButton(panelLeft() + 8, panelTop() + 30, 60, Component.literal("Craft"),
                preview::open));
        for (var child : children()) {
            if (child instanceof SidePanel panel) {
                sidePanel = panel;
            }
        }
    }

    final class Preview extends PopupWindow {
        TextField amount;
        ScrollList list;
        TextButton start;
        int started;
        int picked = -1;

        Preview() {
            super(150, 110, Component.literal("Craft"));
        }

        @Override
        protected void initWidgets() {
            amount = add(new TextField(left() + 50, top() + 20, 60, Component.literal("Amount"), text -> { }));
            list = add(new ScrollList(left() + 8, top() + 38, 134, 50, Preview::rows, () -> picked, i -> picked = i));
            start = add(new TextButton(left() + 8, top() + 92, 60, Component.literal("Start"), () -> started++));
            add(new TextButton(left() + 82, top() + 92, 60, Component.literal("Cancel"), this::close));
        }

        private static List<ScrollList.Entry> rows() {
            List<ScrollList.Entry> rows = new ArrayList<>();
            for (var item : List.of(Items.IRON_INGOT, Items.GLASS, Items.REDSTONE, Items.DIAMOND, Items.COAL)) {
                rows.add(new ScrollList.Entry(new ItemStack(item), new ItemStack(item).getHoverName()));
            }
            return rows;
        }

        @Override
        protected void drawContents(Canvas canvas, int mouseX, int mouseY) {
            canvas.text(Component.literal("Amount"), left() + 8, top() + 23, canvas.color(Color.TEXT_MUTED));
        }

        @Override
        protected void onClosed() {
            closed++;
        }
    }

    private static final class Upgrades extends AbstractContainerMenu {
        Upgrades() {
            super(null, 0);
            SimpleContainer cards = new SimpleContainer(STRIP.slotCount());
            cards.setItem(0, new ItemStack(Items.ENDER_PEARL));
            for (int i = 0; i < STRIP.slotCount(); i++) {
                addSlot(slot(cards, i, STRIP.slot(i).x() + 1, STRIP.slot(i).y() + 1));
            }
        }

        @Override
        public ItemStack quickMoveStack(Player player, int index) {
            return ItemStack.EMPTY;
        }

        @Override
        public boolean stillValid(Player player) {
            return true;
        }
    }
}
