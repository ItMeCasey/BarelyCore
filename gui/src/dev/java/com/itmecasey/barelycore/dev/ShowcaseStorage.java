package com.itmecasey.barelycore.dev;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.MouseKey;
import com.itmecasey.barelycore.api.client.widget.GhostFluidSlot;
import com.itmecasey.barelycore.api.client.widget.ItemGrid;
import com.itmecasey.barelycore.api.client.widget.ScrollArea;
import com.itmecasey.barelycore.api.client.widget.SectionHeader;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/** Development-only page with the scrolling widgets and the fluid filter. */
final class ShowcaseStorage extends ShowcaseBase {
    private static final String[] LOG = {"Imported 64 Iron Ingot", "Exported 16 Oak Log", "Imported 12 Diamond",
            "Exported 64 Cobblestone", "Imported 8 Gold Ingot", "Exported 32 Redstone Dust"};

    int picked = -2;
    int line = -1;
    Fluid fluid = Fluids.WATER;

    ItemGrid grid;
    ScrollArea area;
    GhostFluidSlot empty;

    private final List<ItemGrid.Entry> items = new ArrayList<>();

    ShowcaseStorage(Inventory inventory) {
        super(new ShowcaseScreen.EmptyMenu(), inventory, Component.literal("Barely Core"), 176, 214);
        var kinds = List.of(Items.IRON_INGOT, Items.GOLD_INGOT, Items.DIAMOND, Items.EMERALD, Items.REDSTONE,
                Items.COAL, Items.COPPER_INGOT, Items.LAPIS_LAZULI, Items.QUARTZ, Items.STONE, Items.OAK_LOG,
                Items.GLASS);
        long[] counts = {1, 12, 640, 1250, 34_000, 5_600_000, 64};
        for (int i = 0; i < 60; i++) {
            items.add(new ItemGrid.Entry(new ItemStack(kinds.get(i % kinds.size())), counts[i % counts.length]));
        }
    }

    @Override
    protected void initWidgets() {
        int x = panelLeft() + 7;
        int y = panelTop() + 18;
        addRenderableWidget(new SectionHeader(x, y, 162, Component.literal("Storage")));
        grid = addRenderableWidget(new ItemGrid(x, y + 12, 8, 4, () -> items, (index, key) -> picked = index));
        addRenderableWidget(new SectionHeader(x, y + 90, 162, Component.literal("Fluid filter")));
        addRenderableWidget(new GhostFluidSlot(x, y + 102, () -> fluid, () -> fluid = Fluids.EMPTY,
                Component.literal("Filter")));
        empty = addRenderableWidget(new GhostFluidSlot(x + 20, y + 102, () -> Fluids.LAVA, () -> { },
                Component.literal("Filter")).onDrop(dropped -> fluid = dropped));
        addRenderableWidget(new SectionHeader(x, y + 126, 162, Component.literal("Log")));
        area = addRenderableWidget(new ScrollArea(x, y + 138, 162, 52, new ScrollArea.Content() {
            @Override
            public int height() {
                return 12 * 10;
            }

            @Override
            public void draw(Canvas canvas, int left, int top, int width, int mouseX, int mouseY) {
                for (int i = 0; i < 12; i++) {
                    canvas.text(Component.literal(LOG[i % LOG.length]), left + 2, top + i * 10 + 1,
                            canvas.color(i == line ? Color.ACCENT : Color.TEXT));
                }
            }

            @Override
            public boolean click(double cx, double cy, MouseKey key) {
                line = (int) cy / 10;
                return true;
            }
        }, Component.literal("Log")));
    }
}
