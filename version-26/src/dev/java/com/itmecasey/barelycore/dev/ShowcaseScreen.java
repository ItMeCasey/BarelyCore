package com.itmecasey.barelycore.dev;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.screen.CoreContainerScreen;
import com.itmecasey.barelycore.api.client.widget.Gauge;
import com.itmecasey.barelycore.api.client.widget.GhostSlot;
import com.itmecasey.barelycore.api.client.widget.GlyphButton;
import com.itmecasey.barelycore.api.client.widget.ProgressArrow;
import com.itmecasey.barelycore.api.client.widget.SidePanel;
import com.itmecasey.barelycore.api.client.widget.ThemeButton;
import com.itmecasey.barelycore.api.client.widget.ToggleGlyphButton;
import com.itmecasey.barelycore.api.gui.Glyph;
import com.itmecasey.barelycore.api.layout.Dock;
import com.itmecasey.barelycore.api.layout.FaceLabel;
import com.itmecasey.barelycore.api.layout.GlyphSidePanelLayout;
import com.itmecasey.barelycore.api.layout.Rect;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;

/** Development-only screen with every widget, for screenshots and click checks. */
final class ShowcaseScreen extends CoreContainerScreen<ChestMenu> {
    int presses;
    boolean toggled = true;
    ItemStack filter = ItemStack.EMPTY;

    GlyphButton importButton;
    GhostSlot ghostSlot;
    SidePanel sidePanel;
    private ProgressArrow arrow;
    private Gauge energy;
    private Gauge water;

    ShowcaseScreen(Inventory inventory) {
        super(ChestMenu.oneRow(0, inventory), inventory, Component.literal("Barely Core"), 176, 214);
    }

    @Override
    protected void initWidgets() {
        int x = panelLeft() + 7;
        int y = panelTop() + 137;
        importButton = addRenderableWidget(GlyphButton.colored(x, y, 21, Glyph.MODE_IMPORT, 0xFF4A7FD8, () -> true,
                () -> presses++, Component.literal("Import")));
        addRenderableWidget(GlyphButton.colored(x + 26, y, 21, Glyph.MODE_EXPORT, 0xFFE8913A, () -> false,
                () -> presses++, Component.literal("Export")));
        addRenderableWidget(GlyphButton.raised(x + 52, y, 21, Glyph.DIST_ROUND_ROBIN, 0xFF55B85A, () -> true,
                () -> presses++, Component.literal("Round robin")));
        addRenderableWidget(GlyphButton.raised(x + 78, y, 17, Glyph.PRIORITY_UP, 0xFF55B85A, () -> false,
                () -> presses++, Component.literal("Priority up")));
        addRenderableWidget(new ToggleGlyphButton(x + 100, y, 21, () -> toggled, Glyph.FILTER_WHITELIST,
                Glyph.FILTER_BLACKLIST, Component.literal("Whitelist"), Component.literal("Blacklist"),
                () -> toggled = !toggled));
        addRenderableWidget(new ThemeButton(x + 141, y, 21));
        int row = y + 27;
        ghostSlot = addRenderableWidget(new GhostSlot(x, row, () -> filter, new ItemStack(Items.HOPPER),
                () -> presses++, Component.literal("Filter")).onDrop(stack -> filter = stack));
        addRenderableWidget(new GhostSlot(x + 22, row, () -> new ItemStack(Items.DIAMOND), ItemStack.EMPTY,
                () -> presses++, Component.literal("Filter")));
        arrow = addRenderableWidget(new ProgressArrow(x + 52, row, 24, 17, 0));
        energy = addRenderableWidget(new Gauge(x + 90, row, 14, 42, Component.literal("Energy"), "FE"));
        water = addRenderableWidget(new Gauge(x + 110, row, 14, 42, Component.literal("Fluid"), "mB"));
        Dock dock = Dock.beside(panelLeft(), panelWidth(), 0, GlyphSidePanelLayout.WIDTH, SidePanel.TOGGLE);
        sidePanel = addRenderableWidget(new SidePanel(dock, panelTop() + 6, Glyph.ITEMS, Component.literal("Sides"),
                new Faces()));
    }

    @Override
    protected void updateWidgets() {
        arrow.update(130, 200);
        energy.update(7_200, 10_000, 0xFFC04040);
        water.update(2_500, 4_000, Fluids.WATER, Blocks.WATER.getName());
    }

    /** Whether vanilla would treat a click here as outside the screen and drop the carried stack. */
    boolean outside(double x, double y) {
        return hasClickedOutside(x, y, panelLeft(), panelTop());
    }

    private static final class Faces implements SidePanel.Content {
        private final GlyphSidePanelLayout layout = new GlyphSidePanelLayout(3);

        @Override
        public int width() {
            return GlyphSidePanelLayout.WIDTH;
        }

        @Override
        public int height() {
            return GlyphSidePanelLayout.HEIGHT;
        }

        @Override
        public void draw(Canvas canvas, int left, int top, int mouseX, int mouseY) {
            Glyph[] tabs = {Glyph.ITEMS, Glyph.FLUID, Glyph.ENERGY};
            for (int i = 0; i < tabs.length; i++) {
                Rect tab = layout.tab(i).move(left, top);
                canvas.glyphIn(tabs[i], tab.x(), tab.y(), tab.width(), tab.height(),
                        canvas.color(com.itmecasey.barelycore.api.theme.Theme.Color.TEXT));
            }
            for (FaceLabel label : FaceLabel.values()) {
                Rect face = layout.face(label).move(left, top);
                com.itmecasey.barelycore.api.client.Panels.bevelBox(canvas, face.x(), face.y(), face.width(), 0xFF8A8A8A);
                canvas.glyphIn(Glyph.MODE_OPEN, face.x(), face.y(), face.width(), face.height(), 0xFFFFFFFF);
            }
            Rect[] buttons = {layout.allOffButton(), layout.copyButton(), layout.resetButton()};
            Glyph[] glyphs = {Glyph.ACTION_ALL_OFF, Glyph.ACTION_COPY, Glyph.ACTION_RESET};
            for (int i = 0; i < buttons.length; i++) {
                Rect button = buttons[i].move(left, top);
                com.itmecasey.barelycore.api.client.Panels.raised(canvas, button.x(), button.y(), button.width(), button.height());
                canvas.glyphIn(glyphs[i], button.x(), button.y(), button.width(), button.height(),
                        canvas.color(com.itmecasey.barelycore.api.theme.Theme.Color.TEXT));
            }
        }
    }
}
