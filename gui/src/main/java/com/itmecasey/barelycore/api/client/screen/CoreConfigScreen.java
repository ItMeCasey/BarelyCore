package com.itmecasey.barelycore.api.client.screen;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.TextField;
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
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.screens.Screen;

/**
 * The screen of the values a mod defined through {@code BarelyCoreConfigs}: one control per value, grouped by section,
 * a page at a time. A change is written to the config file when it is made. A {@code SYNCED} value is the default for
 * new worlds on the title screen, the world's own in a single player world, and read only on someone else's server.
 * Open it from a mod's own button, or have the loader's Config button open it with
 * {@code BarelyCoreClient.configScreen}.
 */
public class CoreConfigScreen extends CoreScreen {
    private static final int WIDTH = 320;
    private static final int HEIGHT = 208;
    private static final int MARGIN = 10;
    private static final int ROW = ConfigWidgets.ROW;
    private static final int ROWS = 10;
    private static final int CONTROL = 100;
    private static final int RESET = ConfigWidgets.RESET;
    private static final int SLIDER_SPAN = 200;

    private final Screen parent;
    private final String modId;
    private final List<List<ConfigWidgets.Row>> pages = new ArrayList<>();
    private final List<Runnable> refresh = new ArrayList<>();
    private int page;

    public CoreConfigScreen(Screen parent, String modId, Component title) {
        super(title, WIDTH, HEIGHT);
        this.parent = parent;
        this.modId = modId;
        Minecraft minecraft = Minecraft.getInstance();
        ConfigViews.Place place = minecraft.level == null ? ConfigViews.Place.MENU
                : minecraft.getSingleplayerServer() == null ? ConfigViews.Place.SERVER : ConfigViews.Place.WORLD;
        Path game = minecraft.gameDirectory.toPath();
        paginate(ConfigViews.of(modId, place, game, game.resolve("config")));
    }

    private void paginate(List<ConfigViews.View> views) {
        List<ConfigWidgets.Row> current = new ArrayList<>();
        String shown = null;
        for (ConfigViews.View view : views) {
            String title = header(view);
            boolean header = !title.isEmpty() && !title.equals(shown);
            if (current.size() + (header ? 2 : 1) > ROWS) {
                pages.add(current);
                current = new ArrayList<>();
                header = !title.isEmpty();
            }
            if (header) {
                current.add(new ConfigWidgets.Row(title, null));
            }
            shown = title;
            current.add(new ConfigWidgets.Row(null, view.entry()));
        }
        if (!current.isEmpty()) {
            pages.add(current);
        }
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

    @Override
    protected void initWidgets() {
        refresh.clear();
        if (pages.isEmpty()) {
            addRenderableWidget(new TextButton(panelLeft() + panelWidth() - MARGIN - 52,
                    panelTop() + panelHeight() - 18, 52, Component.translatable("gui.barelycore.close"), this::onClose));
            return;
        }
        page = Math.max(0, Math.min(page, pages.size() - 1));
        int y = panelTop() + 22;
        for (ConfigWidgets.Row row : pages.get(page)) {
            if (row.header() != null) {
                addRenderableWidget(new SectionHeader(panelLeft() + MARGIN, y + 2, panelWidth() - 2 * MARGIN,
                        Component.literal(row.header())));
            } else {
                entryRow(row.entry(), y);
            }
            y += ROW;
        }
        int bottom = panelTop() + panelHeight() - 18;
        addRenderableWidget(GlyphButton.plain(panelLeft() + MARGIN, bottom, GlyphButton.SIZE, Glyph.ARROW_LEFT,
                () -> false, () -> turn(-1), Component.translatable("gui.barelycore.previous")));
        addRenderableWidget(GlyphButton.plain(panelLeft() + MARGIN + 66, bottom, GlyphButton.SIZE, Glyph.ARROW_RIGHT,
                () -> false, () -> turn(1), Component.translatable("gui.barelycore.next")));
        addRenderableWidget(new TextButton(panelLeft() + panelWidth() - MARGIN - 52, bottom, 52,
                Component.translatable("gui.barelycore.close"), this::onClose));
    }

    private void turn(int by) {
        int next = page + by;
        if (next >= 0 && next < pages.size()) {
            page = next;
            rebuildWidgets();
        }
    }

    private void entryRow(ConfigEntry entry, int y) {
        int left = panelLeft() + MARGIN;
        int resetX = panelLeft() + panelWidth() - MARGIN - RESET;
        int controlX = resetX - 4 - CONTROL;
        Component name = ConfigWidgets.label(entry);
        ConfigEntry.Kind kind = entry.kind();
        boolean toggle = kind == ConfigEntry.Kind.BOOLEAN;
        boolean editable = entry.editable();
        if (kind == ConfigEntry.Kind.BOOLEAN) {
            addRenderableWidget(new CheckBox(left, y, () -> (Boolean) entry.value(),
                    () -> entry.set(!(Boolean) entry.value()), name)).active = editable;
        } else if (kind == ConfigEntry.Kind.INT && (long) entry.max().intValue() - entry.min().intValue() <= SLIDER_SPAN) {
            addRenderableWidget(new ValueSlider(controlX, y, CONTROL, entry.min().intValue(), entry.max().intValue(),
                    () -> (Integer) entry.value(), entry::set, name)).active = editable;
        } else if (kind == ConfigEntry.Kind.ENUM) {
            List<Component> options = entry.options().stream()
                    .map(option -> (Component) Component.literal(ConfigText.humanize(option))).toList();
            addRenderableWidget(new Dropdown(controlX, y, CONTROL, options,
                    () -> entry.options().indexOf(((Enum<?>) entry.value()).name()),
                    index -> entry.set(entry.options().get(index)), name)).active = editable;
        } else {
            text(entry, controlX, y, name, editable);
        }
        addRenderableWidget(new ConfigWidgets.RowLabel(left, y, controlX - 4 - left, entry, !toggle));
        ConfigWidgets.ResetButton reset = addRenderableWidget(new ConfigWidgets.ResetButton(resetX, y, entry));
        refresh.add(reset::sync);
        reset.sync();
    }

    /** A text box for a string or a number; what is typed is taken once it is a value the entry allows. */
    private void text(ConfigEntry entry, int x, int y, Component name, boolean editable) {
        TextField field = new TextField(x, y, CONTROL, name, typed -> {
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
        addRenderableWidget(field);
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
            canvas.text(count, panelLeft() + MARGIN + GlyphButton.SIZE + (54 - canvas.textWidth(count)) / 2 + 6,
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
