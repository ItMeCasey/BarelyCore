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
import com.itmecasey.barelycore.internal.config.ConfigRegistry;
import com.itmecasey.barelycore.internal.config.ConfigText;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.screens.Screen;

/**
 * The screen of the values a mod defined through {@code BarelyCoreConfigs}: one control per value, grouped by section,
 * a page at a time. A change is written to the config file when it is made. Open it from a mod's own button, or have
 * the loader's Config button open it with {@code BarelyCoreClient.configScreen}.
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
        paginate(ConfigRegistry.entries(modId));
    }

    private void paginate(List<ConfigEntry> entries) {
        List<ConfigWidgets.Row> current = new ArrayList<>();
        List<String> shown = null;
        for (ConfigEntry entry : entries) {
            boolean header = !entry.path().isEmpty() && !entry.path().equals(shown);
            if (current.size() + (header ? 2 : 1) > ROWS) {
                pages.add(current);
                current = new ArrayList<>();
                shown = null;
                header = !entry.path().isEmpty();
            }
            if (header) {
                current.add(new ConfigWidgets.Row(String.join(" / ", entry.path().stream().map(ConfigText::humanize).toList()), null));
            }
            shown = entry.path();
            current.add(new ConfigWidgets.Row(null, entry));
        }
        if (!current.isEmpty()) {
            pages.add(current);
        }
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
        boolean toggle = entry.kind() == ConfigEntry.Kind.BOOLEAN && entry.editable();
        if (!entry.editable()) {
            addRenderableWidget(new ConfigWidgets.RowLabel(left, y, controlX - 4 - left, entry, true));
            return;
        }
        ConfigEntry.Kind kind = entry.kind();
        if (kind == ConfigEntry.Kind.BOOLEAN) {
            addRenderableWidget(new CheckBox(left, y, () -> (Boolean) entry.value(),
                    () -> entry.set(!(Boolean) entry.value()), name));
        } else if (kind == ConfigEntry.Kind.INT && (long) entry.max().intValue() - entry.min().intValue() <= SLIDER_SPAN) {
            addRenderableWidget(new ValueSlider(controlX, y, CONTROL, entry.min().intValue(), entry.max().intValue(),
                    () -> (Integer) entry.value(), entry::set, name));
        } else if (kind == ConfigEntry.Kind.ENUM) {
            List<Component> options = entry.options().stream()
                    .map(option -> (Component) Component.literal(ConfigText.humanize(option))).toList();
            addRenderableWidget(new Dropdown(controlX, y, CONTROL, options,
                    () -> entry.options().indexOf(((Enum<?>) entry.value()).name()),
                    index -> entry.set(entry.options().get(index)), name));
        } else {
            text(entry, controlX, y, name);
        }
        addRenderableWidget(new ConfigWidgets.RowLabel(left, y, controlX - 4 - left, entry, !toggle));
        ConfigWidgets.ResetButton reset = addRenderableWidget(new ConfigWidgets.ResetButton(resetX, y, entry));
        refresh.add(reset::sync);
        reset.sync();
    }

    /** A text box for a string or a number; what is typed is taken once it is a value the entry allows. */
    private void text(ConfigEntry entry, int x, int y, Component name) {
        TextField field = new TextField(x, y, CONTROL, name, typed -> {
            Object parsed = parse(entry, typed);
            if (parsed != null && entry.accepts(parsed) && !parsed.equals(entry.value())) {
                entry.set(parsed);
            }
        });
        field.setMaxLength(256);
        field.setValue(String.valueOf(entry.value()));
        addRenderableWidget(field);
    }

    private static Object parse(ConfigEntry entry, String typed) {
        try {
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
