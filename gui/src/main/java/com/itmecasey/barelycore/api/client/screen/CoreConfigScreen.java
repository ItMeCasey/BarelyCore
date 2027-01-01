package com.itmecasey.barelycore.api.client.screen;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.TextField;
import com.itmecasey.barelycore.internal.config.ConfigPages;
import com.itmecasey.barelycore.api.client.widget.ScrollArea;
import com.itmecasey.barelycore.api.client.SearchBox;
import com.itmecasey.barelycore.api.client.MouseKey;
import com.itmecasey.barelycore.api.client.widget.CheckBox;
import com.itmecasey.barelycore.api.client.widget.Dropdown;
import com.itmecasey.barelycore.api.client.widget.GlyphButton;
import com.itmecasey.barelycore.api.client.widget.SectionHeader;
import com.itmecasey.barelycore.api.client.widget.TextButton;
import com.itmecasey.barelycore.api.client.widget.ValueSlider;
import com.itmecasey.barelycore.api.config.ConfigEntry;
import com.itmecasey.barelycore.api.gui.Glyph;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import com.itmecasey.barelycore.internal.ConfigWidgets;
import com.itmecasey.barelycore.internal.Screens;
import com.itmecasey.barelycore.internal.config.ConfigText;
import com.itmecasey.barelycore.internal.config.ConfigViews;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.screens.Screen;

/**
 * The screen of the values a mod defined through {@code BarelyCoreConfigs}: one control per value, grouped by section,
 * a page at a time, with a list of the sections and a search box on the left. The window is as tall as the screen
 * allows, and a section is only split over two pages when it is longer than one. A change is written to the config file
 * when it is made. A {@code SYNCED} value is the default for new worlds on the title screen, the world's own in a single
 * player world, and read only on someone else's server. Open it from a mod's own button, or have the loader's Config
 * button open it with {@code BarelyCoreClient.configScreen}.
 */
public class CoreConfigScreen extends CoreScreen {
    private static final int WIDTH = 320;
    private static final int HEIGHT = 208;
    private static final int MARGIN = 10;
    private static final int ROW = ConfigWidgets.ROW;
    private static final int TOP = 22;
    private static final int BOTTOM = 26;
    private static final int MIN_ROWS = 10;
    /** Kept free around the window; also room for the column of buttons beside it. */
    private static final int EDGE_X = 24;
    private static final int EDGE_Y = 12;
    private static final int CONTENT = 300;
    private static final int SIDE_MIN = 64;
    private static final int SIDE_MAX = 130;
    private static final int GAP = 6;
    private static final int CATEGORY = 12;
    private static final int SEARCH = 18;
    private static final int CONTROL = 100;
    private static final int RESET = ConfigWidgets.RESET;
    private static final int SLIDER_SPAN = 200;

    private final Screen parent;
    private final String modId;
    private final List<ConfigPages.Section<ConfigEntry>> sections;
    private final List<ConfigPages.Section<ConfigEntry>> found = new ArrayList<>();
    private List<List<ConfigPages.Line>> pages = List.of();
    private final List<AbstractWidget> shown = new ArrayList<>();
    private final List<Runnable> refresh = new ArrayList<>();
    private String query = "";
    private int page;
    private int rows;
    private int side;

    public CoreConfigScreen(Screen parent, String modId, Component title) {
        super(title, WIDTH, HEIGHT);
        this.parent = parent;
        this.modId = modId;
        Minecraft minecraft = Minecraft.getInstance();
        ConfigViews.Place place = minecraft.level == null ? ConfigViews.Place.MENU
                : minecraft.getSingleplayerServer() == null ? ConfigViews.Place.SERVER : ConfigViews.Place.WORLD;
        Path game = minecraft.gameDirectory.toPath();
        sections = sections(ConfigViews.of(modId, place, game, game.resolve("config")));
    }

    /** Values under the same header together, the ones with no header first. */
    private static List<ConfigPages.Section<ConfigEntry>> sections(List<ConfigViews.View> views) {
        Map<String, List<ConfigEntry>> grouped = new LinkedHashMap<>();
        grouped.put("", new ArrayList<>());
        for (ConfigViews.View view : views) {
            grouped.computeIfAbsent(header(view), title -> new ArrayList<>()).add(view.entry());
        }
        return grouped.entrySet().stream().filter(group -> !group.getValue().isEmpty())
                .map(group -> new ConfigPages.Section<>(group.getKey(), group.getValue())).toList();
    }

    private static String header(ConfigViews.View view) {
        String section = String.join(" / ", view.entry().path().stream().map(ConfigText::humanize).toList());
        if (view.scope() == ConfigViews.Scope.OWN) {
            return section;
        }
        String scope = Component.translatable(view.scope() == ConfigViews.Scope.SERVER
                ? "gui.barelycore.config.server" : "gui.barelycore.config.new_worlds").getString();
        return section.isEmpty() ? scope : section + " (" + scope + ")";
    }

    private static String category(ConfigPages.Section<ConfigEntry> section) {
        return section.title().isEmpty() ? Component.translatable("gui.barelycore.config.general").getString()
                : section.title();
    }

    @Override
    protected void init() {
        if (!sections.isEmpty()) {
            int longest = sections.stream().mapToInt(section -> font.width(category(section))).max().orElse(0);
            int room = width - 2 * EDGE_X - 2 * MARGIN - GAP;
            side = Math.max(SIDE_MIN, Math.min(longest + 12, Math.min(SIDE_MAX, room - CONTENT)));
            int fit = Math.max(1, (height - 2 * EDGE_Y - TOP - BOTTOM) / ROW);
            rows = Math.min(fit, Math.max(MIN_ROWS, ConfigPages.lines(sections)));
            setPanelSize(2 * MARGIN + side + GAP + Math.min(CONTENT, room - side), TOP + rows * ROW + BOTTOM);
        }
        super.init();
    }

    @Override
    protected void initWidgets() {
        shown.clear();
        refresh.clear();
        int bottom = panelTop() + panelHeight() - 18;
        addRenderableWidget(new TextButton(panelLeft() + panelWidth() - MARGIN - 52, bottom, 52,
                Component.translatable("gui.barelycore.close"), this::onClose));
        if (sections.isEmpty()) {
            return;
        }
        SearchBox search = new SearchBox(panelLeft() + MARGIN, panelTop() + TOP, side, typed -> {
            if (!typed.equals(query)) {
                query = typed;
                page = 0;
                filter();
                showPage();
            }
        });
        search.setValue(query);
        addRenderableWidget(search);
        addRenderableWidget(new ScrollArea(panelLeft() + MARGIN, panelTop() + TOP + SEARCH, side,
                rows * ROW - SEARCH, new Categories(), Component.translatable("gui.barelycore.config.categories")));
        filter();
        showPage();
    }

    private void filter() {
        found.clear();
        found.addAll(ConfigPages.search(sections, query, CoreConfigScreen::category,
                entry -> ConfigWidgets.label(entry).getString()));
        pages = ConfigPages.paginate(found, rows);
    }

    /** Swaps the rows for those of the current page; the search box and the section list stay as they are. */
    private void showPage() {
        if (shown.contains(getFocused())) {
            setFocused(null);
        }
        shown.forEach(this::removeWidget);
        shown.clear();
        refresh.clear();
        page = Math.max(0, Math.min(page, pages.size() - 1));
        if (pages.isEmpty()) {
            return;
        }
        int y = panelTop() + TOP;
        for (ConfigPages.Line line : pages.get(page)) {
            ConfigPages.Section<ConfigEntry> section = found.get(line.section());
            if (line.entry() < 0) {
                show(new SectionHeader(contentLeft(), y + 2, contentRight() - contentLeft(),
                        Component.literal(section.title())));
            } else {
                entryRow(section.values().get(line.entry()), y);
            }
            y += ROW;
        }
        if (pages.size() > 1) {
            int bottom = panelTop() + panelHeight() - 18;
            show(GlyphButton.plain(contentLeft(), bottom, GlyphButton.SIZE, Glyph.ARROW_LEFT,
                    () -> false, () -> turn(-1), Component.translatable("gui.barelycore.previous")));
            show(GlyphButton.plain(contentLeft() + 66, bottom, GlyphButton.SIZE, Glyph.ARROW_RIGHT,
                    () -> false, () -> turn(1), Component.translatable("gui.barelycore.next")));
        }
    }

    private <T extends AbstractWidget> T show(T widget) {
        shown.add(widget);
        return addRenderableWidget(widget);
    }

    private void turn(int by) {
        int next = page + by;
        if (next >= 0 && next < pages.size()) {
            page = next;
            showPage();
        }
    }

    private int contentLeft() {
        return panelLeft() + MARGIN + side + GAP;
    }

    private int contentRight() {
        return panelLeft() + panelWidth() - MARGIN;
    }

    /** The names of the sections; the ones on this page are marked, and a click goes to where one starts. */
    private final class Categories implements ScrollArea.Content {
        @Override
        public int height() {
            return found.size() * CATEGORY;
        }

        @Override
        public void draw(Canvas canvas, int x, int y, int width, int mouseX, int mouseY) {
            for (int i = 0; i < found.size(); i++) {
                int index = i;
                int top = y + i * CATEGORY;
                boolean on = !pages.isEmpty() && pages.get(page).stream().anyMatch(line -> line.section() == index);
                boolean hovered = mouseX >= x && mouseX < x + width && mouseY >= top && mouseY < top + CATEGORY;
                if (on || hovered) {
                    canvas.fill(x, top, x + width, top + CATEGORY, canvas.color(on ? Color.BUTTON : Color.HOVER));
                }
                canvas.text(Component.literal(category(found.get(i))), x + 3, top + 2,
                        canvas.color(on ? Color.ACCENT : Color.TEXT));
            }
        }

        @Override
        public boolean click(double x, double y, MouseKey key) {
            int index = (int) y / CATEGORY;
            if (key != MouseKey.LEFT || y < 0 || index >= found.size()) {
                return false;
            }
            page = ConfigPages.pageOf(pages, index);
            showPage();
            return true;
        }
    }

    private void entryRow(ConfigEntry entry, int y) {
        int left = contentLeft();
        int resetX = contentRight() - RESET;
        // Narrower on a small window, to leave room for the name.
        int control = Math.min(CONTROL, (contentRight() - left) * 2 / 5);
        int controlX = resetX - 4 - control;
        Component name = ConfigWidgets.label(entry);
        ConfigEntry.Kind kind = entry.kind();
        boolean toggle = kind == ConfigEntry.Kind.BOOLEAN;
        boolean editable = entry.editable();
        // First, so that a long checkbox name running under it cannot take its click.
        ConfigWidgets.ResetButton reset = show(new ConfigWidgets.ResetButton(resetX, y, entry));
        if (kind == ConfigEntry.Kind.BOOLEAN) {
            show(new CheckBox(left, y, () -> (Boolean) entry.value(),
                    () -> entry.set(!(Boolean) entry.value()), name)).active = editable;
        } else if (kind == ConfigEntry.Kind.INT && (long) entry.max().intValue() - entry.min().intValue() <= SLIDER_SPAN) {
            show(new ValueSlider(controlX, y, control, entry.min().intValue(), entry.max().intValue(),
                    () -> (Integer) entry.value(), entry::set, name)).active = editable;
        } else if (kind == ConfigEntry.Kind.ENUM) {
            List<Component> options = entry.options().stream()
                    .map(option -> (Component) Component.literal(ConfigText.humanize(option))).toList();
            show(new Dropdown(controlX, y, control, options,
                    () -> entry.options().indexOf(((Enum<?>) entry.value()).name()),
                    index -> entry.set(entry.options().get(index)), name)).active = editable;
        } else {
            text(entry, controlX, y, control, name, editable);
        }
        show(new ConfigWidgets.RowLabel(left, y, controlX - 4 - left, entry, !toggle));
        refresh.add(reset::sync);
        reset.sync();
    }

    /** A text box for a string or a number; what is typed is taken once it is a value the entry allows. */
    private void text(ConfigEntry entry, int x, int y, int width, Component name, boolean editable) {
        TextField field = new TextField(x, y, width, name, typed -> {
            Object parsed = parse(entry, typed);
            if (parsed != null && entry.editable() && entry.accepts(parsed) && !parsed.equals(entry.value())) {
                entry.set(parsed);
            }
        });
        field.setMaxLength(256);
        field.setValue(entry.value() instanceof List<?> list ? String.join(", ", list.stream().map(String::valueOf).toList())
                : String.valueOf(entry.value()));
        field.setEditable(editable);
        field.active = editable;
        show(field);
    }

    private static Object parse(ConfigEntry entry, String typed) {
        try {
            if (entry.kind() == ConfigEntry.Kind.LIST) {
                return java.util.Arrays.stream(typed.split(",")).map(String::strip).filter(part -> !part.isEmpty()).toList();
            }
            if (entry.kind() == ConfigEntry.Kind.INT) {
                return Integer.valueOf(typed.strip());
            }
            return entry.kind() == ConfigEntry.Kind.DOUBLE ? (Object) Double.valueOf(typed.strip()) : typed;
        } catch (NumberFormatException invalid) {
            return null;
        }
    }

    @Override
    protected void updateWidgets() {
        refresh.forEach(Runnable::run);
    }

    @Override
    protected void drawBackground(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        super.drawBackground(canvas, mouseX, mouseY, partialTick);
        if (pages.size() > 1) {
            Component count = Component.literal((page + 1) + " / " + pages.size());
            canvas.text(count, contentLeft() + GlyphButton.SIZE + (54 - canvas.textWidth(count)) / 2 + 6,
                    panelTop() + panelHeight() - 16, canvas.color(Color.TEXT_MUTED));
        }
    }

    @Override
    public void onClose() {
        Screens.open(parent);
    }

    public String modId() {
        return modId;
    }
}
