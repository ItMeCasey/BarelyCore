package com.itmecasey.barelycore.dev;

import com.itmecasey.barelycore.api.client.SearchBox;
import com.itmecasey.barelycore.api.client.widget.SlideSwitch;
import com.itmecasey.barelycore.api.client.widget.RadioButton;
import com.itmecasey.barelycore.api.client.widget.CheckBox;
import com.itmecasey.barelycore.api.client.widget.Gauge;
import com.itmecasey.barelycore.api.client.widget.GhostSlot;
import com.itmecasey.barelycore.api.client.widget.GlyphButton;
import com.itmecasey.barelycore.api.client.widget.ProgressArrow;
import com.itmecasey.barelycore.api.client.widget.RedstoneButton;
import com.itmecasey.barelycore.api.client.widget.ScrollList;
import com.itmecasey.barelycore.api.client.widget.SideConfig;
import com.itmecasey.barelycore.api.client.widget.SidePanel;
import com.itmecasey.barelycore.api.client.widget.TabBar;
import com.itmecasey.barelycore.api.client.widget.ToggleGlyphButton;
import com.itmecasey.barelycore.api.client.widget.UpgradeStrip;
import com.itmecasey.barelycore.api.gui.FaceState;
import com.itmecasey.barelycore.api.gui.Glyph;
import com.itmecasey.barelycore.api.layout.FaceLabel;
import com.itmecasey.barelycore.api.layout.UpgradeStripLayout;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;

/** Development-only screens with every widget, for screenshots and click checks. */
final class ShowcaseScreen extends ShowcaseBase {
    int presses;
    boolean toggled = true;
    ItemStack filter = ItemStack.EMPTY;
    int redstone = 1;
    int tab;
    int picked = 1;
    String search = "";

    GlyphButton importButton;
    GhostSlot ghostSlot;
    SidePanel sidePanel;
    ScrollList list;
    CheckBox checkBox;
    RadioButton secondChoice;
    SlideSwitch slide;
    boolean checked = true;
    int choice;
    boolean slid = true;
    boolean other;
    final Faces faces = new Faces();
    private final boolean second;
    private ProgressArrow arrow;
    private Gauge energy;
    private Gauge water;

    private ShowcaseScreen(AbstractContainerMenu menu, Inventory inventory, boolean second) {
        super(menu, inventory, Component.literal("Barely Core"), 176, 214);
        this.second = second;
    }

    /** The first page has the slots and machine widgets, the second the tabs, search box, list and upgrade strip. */
    static ShowcaseScreen page(Inventory inventory, boolean second) {
        AbstractContainerMenu menu = second ? new EmptyMenu() : ChestMenu.oneRow(0, inventory);
        return new ShowcaseScreen(menu, inventory, second);
    }

    @Override
    protected void initWidgets() {
        int x = panelLeft() + 7;
        if (second) {
            listPage(x, panelTop() + 18);
            return;
        }
        int y = panelTop() + 137;
        importButton = addRenderableWidget(GlyphButton.colored(x, y, 12, 0xFF3F7BE0, () -> true,
                () -> presses++, Component.literal("Import")));
        addRenderableWidget(GlyphButton.colored(x + 14, y, 12, 0xFFE98B2E, () -> false,
                () -> presses++, Component.literal("Export")));
        addRenderableWidget(GlyphButton.plain(x + 32, y, 12, Glyph.DIST_ROUND_ROBIN, () -> true,
                () -> presses++, Component.literal("Round robin")));
        addRenderableWidget(GlyphButton.plain(x + 46, y, 12, Glyph.PRIORITY_UP, () -> false,
                () -> presses++, Component.literal("Priority up")));
        addRenderableWidget(new ToggleGlyphButton(x + 60, y, 12, () -> toggled, Glyph.FILTER_WHITELIST,
                Glyph.FILTER_BLACKLIST, Component.literal("Whitelist"), Component.literal("Blacklist"),
                () -> toggled = !toggled));
        addRenderableWidget(new RedstoneButton(x + 74, y, 12, () -> redstone, () -> redstone = (redstone + 1) % 3));
        addRenderableWidget(GlyphButton.plain(x + 92, y, 12, Glyph.MODE_IMPORT, () -> false,
                () -> presses++, Component.literal("Import")));
        addRenderableWidget(GlyphButton.plain(x + 106, y, 12, Glyph.MODE_EXPORT, () -> false,
                () -> presses++, Component.literal("Export")));
        addRenderableWidget(GlyphButton.plain(x + 120, y, 12, Glyph.ARROW_LEFT, () -> false,
                () -> presses++, Component.literal("Left")));
        addRenderableWidget(GlyphButton.plain(x + 134, y, 12, Glyph.ARROW_RIGHT, () -> false,
                () -> presses++, Component.literal("Right")));
        addRenderableWidget(GlyphButton.plain(x + 46, y + 38, 12, Glyph.MENU, () -> false,
                () -> presses++, Component.literal("Menu")));
        addRenderableWidget(GlyphButton.plain(x + 60, y + 38, 12, Glyph.PLUS, () -> false,
                () -> presses++, Component.literal("Add")));
        addRenderableWidget(GlyphButton.plain(x + 74, y + 38, 12, Glyph.MINUS, () -> false,
                () -> presses++, Component.literal("Remove")));
        addRenderableWidget(GlyphButton.plain(x + 88, y + 38, 12, Glyph.TRASH, () -> false,
                () -> presses++, Component.literal("Delete")));
        int row = y + 18;
        ghostSlot = addRenderableWidget(new GhostSlot(x, row, () -> filter, new ItemStack(Items.HOPPER),
                () -> presses++, Component.literal("Filter")).onDrop(stack -> filter = stack));
        addRenderableWidget(new GhostSlot(x + 18, row, () -> new ItemStack(Items.DIAMOND), ItemStack.EMPTY,
                () -> presses++, Component.literal("Filter")));
        arrow = addRenderableWidget(new ProgressArrow(x + 46, row + 2, 25, 14, 0));
        energy = addRenderableWidget(new Gauge(x + 112, row, 14, 42, Component.literal("Energy"), "FE"));
        water = addRenderableWidget(new Gauge(x + 132, row, 14, 42, Component.literal("Fluid"), "mB"));
        for (var child : children()) {
            if (child instanceof SidePanel panel) {
                sidePanel = panel;
            }
        }
    }

    /** The first page has a settings menu with the side config, so it shows the hamburger; the second has none. */
    @Override
    protected SidePanel.Content settings() {
        return second ? null : new SideConfig(faces);
    }

    private void listPage(int x, int y) {
        addRenderableWidget(new TabBar(x, y, 162, List.of(new TabBar.Tab(Glyph.ITEMS, Component.literal("Items")),
                new TabBar.Tab(Glyph.FLUID, Component.literal("Fluids")),
                new TabBar.Tab(Glyph.ENERGY, Component.literal("Energy"))), () -> tab, index -> tab = index));
        addRenderableWidget(new SearchBox(x, y + 23, 162, text -> search = text));
        list = addRenderableWidget(new ScrollList(x, y + 43, 162, 110, this::rows, () -> picked,
                index -> picked = index));
        UpgradeStrip strip = new UpgradeStrip(panelLeft(), panelTop(), new UpgradeStripLayout(panelWidth(), 3),
                slot -> false, List.of(new ItemStack(Items.SUGAR), new ItemStack(Items.BUCKET),
                new ItemStack(Items.ENDER_PEARL)));
        int y1 = y + 158;
        int y2 = y1 + 14;
        checkBox = addRenderableWidget(new CheckBox(x, y1, () -> checked, () -> checked = !checked,
                Component.literal("Check")));
        addRenderableWidget(new CheckBox(x, y2, () -> other, () -> other = !other, Component.literal("Check")));
        addRenderableWidget(new RadioButton(x + 56, y1, () -> choice == 0, () -> choice = 0,
                Component.literal("Radio")));
        secondChoice = addRenderableWidget(new RadioButton(x + 56, y2, () -> choice == 1, () -> choice = 1,
                Component.literal("Radio")));
        slide = addRenderableWidget(new SlideSwitch(x + 112, y1, () -> slid, () -> slid = !slid,
                Component.literal("On")));
        addRenderableWidget(new SlideSwitch(x + 112, y2, () -> other, () -> other = !other,
                Component.literal("Off")));
        addRenderableOnly(strip);
        addExtraArea(strip::area);
        var button = new UpgradeStripLayout(panelWidth(), 3).button();
        addRenderableWidget(new RedstoneButton(panelLeft() + button.x(), panelTop() + button.y(), button.width(),
                () -> redstone, () -> redstone = (redstone + 1) % 3));
    }

    private List<ScrollList.Entry> rows() {
        List<ScrollList.Entry> rows = new ArrayList<>();
        for (Item item : new Item[] {Items.IRON_INGOT, Items.GOLD_INGOT, Items.COPPER_INGOT, Items.REDSTONE,
                Items.DIAMOND, Items.EMERALD, Items.COAL, Items.QUARTZ, Items.LAPIS_LAZULI, Items.AMETHYST_SHARD}) {
            ItemStack stack = new ItemStack(item);
            Component name = stack.getHoverName();
            if (name.getString().toLowerCase(Locale.ROOT).contains(search.toLowerCase(Locale.ROOT))) {
                rows.add(new ScrollList.Entry(stack, name));
            }
        }
        return rows;
    }

    @Override
    protected int rightExtra() {
        return second ? 27 : 0;
    }

    @Override
    protected void updateWidgets() {
        if (!second) {
            arrow.update(130, 200);
            energy.update(7_200, 10_000, 0xFFE0524C);
            water.update(2_500, 4_000, Fluids.WATER, Blocks.WATER.getName());
        }
    }

    static final class Faces implements SideConfig.Model {
        private final Map<FaceLabel, FaceState> states = new EnumMap<>(FaceLabel.class);
        private int tab;
        private boolean in = true;
        private boolean out;

        Faces() {
            reset();
        }

        @Override
        public ItemStack neighbor(FaceLabel face) {
            var blocks = List.of(Items.CHEST, Items.FURNACE, Items.HOPPER, Items.OAK_LOG, Items.GRASS_BLOCK);
            int index = face.ordinal();
            return index < blocks.size() ? new ItemStack(blocks.get(index)) : ItemStack.EMPTY;
        }

        @Override
        public List<Glyph> tabs() {
            return List.of(Glyph.ITEMS, Glyph.FLUID, Glyph.ENERGY);
        }

        @Override
        public int tab() {
            return tab;
        }

        @Override
        public void selectTab(int index) {
            tab = index;
        }

        @Override
        public FaceState state(FaceLabel face) {
            return states.get(face);
        }

        @Override
        public void cycle(FaceLabel face, boolean backwards) {
            int count = FaceState.values().length;
            states.put(face, FaceState.values()[Math.floorMod(state(face).ordinal() + (backwards ? -1 : 1), count)]);
        }

        @Override
        public void allOff() {
            states.replaceAll((face, state) -> FaceState.UNSET);
        }

        @Override
        public void copyToAll() {
            FaceState front = state(FaceLabel.FRONT);
            states.replaceAll((face, state) -> front);
        }

        @Override
        public void reset() {
            states.put(FaceLabel.TOP, FaceState.IMPORT);
            states.put(FaceLabel.LEFT, FaceState.EXPORT);
            states.put(FaceLabel.FRONT, FaceState.BOTH);
            states.put(FaceLabel.RIGHT, FaceState.BLOCKED);
            states.put(FaceLabel.BOTTOM, FaceState.UNSET);
            states.put(FaceLabel.BACK, FaceState.IMPORT);
        }

        @Override
        public boolean autoImport() {
            return in;
        }

        @Override
        public boolean autoExport() {
            return out;
        }

        @Override
        public void toggleAutoImport() {
            in = !in;
        }

        @Override
        public void toggleAutoExport() {
            out = !out;
        }
    }

    static final class EmptyMenu extends AbstractContainerMenu {
        EmptyMenu() {
            super(null, 0);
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
