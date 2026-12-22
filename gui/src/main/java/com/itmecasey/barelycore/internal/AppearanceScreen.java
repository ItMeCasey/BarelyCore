package com.itmecasey.barelycore.internal;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.Panels;
import com.itmecasey.barelycore.api.client.Themes;
import com.itmecasey.barelycore.api.client.screen.CoreScreen;
import com.itmecasey.barelycore.api.client.widget.CheckBox;
import com.itmecasey.barelycore.api.client.widget.ColorWheel;
import com.itmecasey.barelycore.api.client.widget.Dropdown;
import com.itmecasey.barelycore.api.client.widget.TextButton;
import com.itmecasey.barelycore.api.client.widget.ValueSlider;
import com.itmecasey.barelycore.api.theme.Theme;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import com.itmecasey.barelycore.internal.appearance.Appearance;
import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** The player's GUI appearance for every screen drawn through Core, with a live preview. */
public final class AppearanceScreen extends CoreScreen {
    private static final int WIDTH = 318;
    private static final int HEIGHT = 245;
    private static final int LEFT = 10;
    private static final int LABEL = 72;
    private static final int CONTROL = 116;
    private static final int RIGHT = 210;
    private static final int TOP = 24;
    private static final int ROW = 17;
    private static final int WHEEL = 78;

    private final Screen parent;
    private boolean styleChanged;

    public AppearanceScreen(Screen parent) {
        super(Component.translatable("gui.barelycore.appearance"), WIDTH, HEIGHT);
        this.parent = parent;
    }

    private static Appearance look() {
        return AppearanceStore.get();
    }

    private static Component name(String key) {
        return Component.translatable("gui.barelycore.appearance." + key);
    }

    private void slider(int row, String key, int min, int max, IntSupplier value, IntConsumer set) {
        addRenderableWidget(new ValueSlider(panelLeft() + LEFT + LABEL, panelTop() + TOP + row * ROW, CONTROL, min, max,
                value, set, name(key)));
    }

    @Override
    protected void initWidgets() {
        int x = panelLeft() + LEFT + LABEL;
        int y = panelTop() + TOP;
        // Dropdowns come after what their open lists cover.
        addRenderableWidget(new CheckBox(x, y + 3 * ROW, () -> look().noise(),
                () -> AppearanceStore.set(look().withNoise(!look().noise())), Component.empty()));
        slider(2, "opacity", 30, 100, () -> look().opacity(), v -> AppearanceStore.set(look().withOpacity(v)));
        slider(4, "range", 1, 64, () -> look().range(), v -> AppearanceStore.set(look().withRange(v)));
        slider(5, "density", 0, 100, () -> look().density(), v -> AppearanceStore.set(look().withDensity(v)));
        slider(6, "grain", 1, 6, () -> look().grain(), v -> AppearanceStore.set(look().withGrain(v)));
        slider(7, "gradient", 0, 100, () -> look().gradient(), v -> AppearanceStore.set(look().withGradient(v)));
        slider(8, "direction", 0, 359, () -> look().direction(), v -> AppearanceStore.set(look().withDirection(v)));
        addRenderableWidget(new CheckBox(x, y + 9 * ROW, () -> look().restyleVanilla(),
                () -> AppearanceStore.set(look().withRestyleVanilla(!look().restyleVanilla())), Component.empty()));
        addRenderableWidget(new CheckBox(x, y + 10 * ROW, () -> look().motion(),
                () -> AppearanceStore.set(look().withMotion(!look().motion())), Component.empty()));
        if (!look().vanilla()) {
            addRenderableWidget(new ColorWheel(panelLeft() + RIGHT + (100 - ColorWheel.widthFor(WHEEL)) / 2,
                    panelTop() + TOP + 12, WHEEL, () -> Themes.current().color(Color.ACCENT),
                    color -> AppearanceStore.set(look().withAccent(color)), name("accent")));
            List<Theme> modes = Themes.all();
            addRenderableWidget(new Dropdown(x, y + ROW, CONTROL, modes.stream().map(Themes::name).toList(),
                    () -> modeIndex(modes), index -> Themes.select(modes.get(index).id()), name("mode")));
        }
        addRenderableWidget(new Dropdown(x, y, CONTROL, List.of(name("style.barely"), name("style.vanilla")),
                () -> look().vanilla() ? 1 : 0, this::style, name("style")));
        int bottom = panelTop() + HEIGHT - 20;
        addRenderableWidget(new TextButton(panelLeft() + LEFT, bottom, 56,
                Component.translatable("gui.barelycore.reset"), this::reset));
        addRenderableWidget(new TextButton(panelLeft() + WIDTH - LEFT - 56, bottom, 56,
                Component.translatable("gui.done"), this::onClose));
    }

    private static int modeIndex(List<Theme> modes) {
        String id = Themes.current().id();
        for (int i = 0; i < modes.size(); i++) {
            if (modes.get(i).id().equals(id)) {
                return i;
            }
        }
        return 0;
    }

    private void style(int index) {
        AppearanceStore.set(look().withVanilla(index == 1));
        styleChanged = true;
    }

    private void reset() {
        AppearanceStore.set(Appearance.DEFAULT);
        styleChanged = true;
    }

    @Override
    protected void updateWidgets() {
        if (styleChanged) {
            styleChanged = false;
            rebuildWidgets();
        }
    }

    @Override
    protected void drawBackground(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        super.drawBackground(canvas, mouseX, mouseY, partialTick);
        int x = panelLeft() + LEFT;
        int y = panelTop() + TOP + 2;
        String[] rows = {"style", look().vanilla() ? null : "mode", "opacity", "noise", "range", "density", "grain",
                "gradient", "direction", "restyleVanilla", "motion"};
        for (int i = 0; i < rows.length; i++) {
            if (rows[i] != null) {
                canvas.text(name(rows[i]), x, y + i * ROW, canvas.color(Color.TEXT));
            }
        }
        int right = panelLeft() + RIGHT;
        if (!look().vanilla()) {
            Component accent = name("accent");
            canvas.text(accent, right + (100 - canvas.textWidth(accent)) / 2, y, canvas.color(Color.TEXT));
        }
        int previewY = panelTop() + 142;
        Panels.panel(canvas, right, previewY, 100, 62);
        canvas.text(name("preview"), right + 8, previewY + 7, canvas.color(Color.TEXT));
        for (int row = 0; row < 2; row++) {
            for (int column = 0; column < 4; column++) {
                Panels.slot(canvas, right + 14 + column * Panels.SLOT, previewY + 19 + row * Panels.SLOT);
            }
        }
    }

    @Override
    public void removed() {
        AppearanceStore.save();
        super.removed();
    }

    @Override
    public void onClose() {
        Screens.open(parent);
    }
}
