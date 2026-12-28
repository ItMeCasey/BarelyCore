package com.itmecasey.barelycore.api.client.widget;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.MouseKey;
import com.itmecasey.barelycore.api.client.Panels;
import com.itmecasey.barelycore.api.gui.FaceState;
import com.itmecasey.barelycore.api.gui.Glyph;
import com.itmecasey.barelycore.api.layout.FaceLabel;
import com.itmecasey.barelycore.api.layout.GlyphSidePanelLayout;
import com.itmecasey.barelycore.api.layout.Rect;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * The inside of a side-config window: resource tabs, the six faces as a cross whose borders are colored by what
 * each does, each showing the block against it, All Off, Copy
 * and Reset, and the Auto Import and Auto Export switches. It shows what the {@link Model} says and passes clicks on.
 * Made from {@link Sides} it has the six faces and nothing else.
 */
public class SideConfig implements SidePanel.Content {
    /** What the six faces do. */
    public interface Sides {
        FaceState state(FaceLabel face);

        /**
         * The block against that face, shown on its button and named in its tooltip; empty for none. Read it
         * on the client, such as {@code new ItemStack(level.getBlockState(pos.relative(side)).getBlock())}.
         */
        default ItemStack neighbor(FaceLabel face) {
            return ItemStack.EMPTY;
        }

        /** A click on a face; {@code backwards} for the right button. */
        void cycle(FaceLabel face, boolean backwards);
    }

    public interface Model extends Sides {
        /** One glyph for each resource tab. */
        List<Glyph> tabs();

        int tab();

        void selectTab(int tab);

        @Override
        FaceState state(FaceLabel face);

        @Override
        default ItemStack neighbor(FaceLabel face) {
            return Sides.super.neighbor(face);
        }

        @Override
        void cycle(FaceLabel face, boolean backwards);

        void allOff();

        void copyToAll();

        void reset();

        boolean autoImport();

        boolean autoExport();

        void toggleAutoImport();

        void toggleAutoExport();
    }

    private final Sides sides;
    /** Null for a window with only the faces. */
    private final Model model;

    public SideConfig(Model model) {
        this.sides = model;
        this.model = model;
    }

    /** Only the six faces: no tabs, buttons or switches. */
    public SideConfig(Sides sides) {
        this.sides = sides;
        this.model = null;
    }

    private GlyphSidePanelLayout layout() {
        return model == null ? GlyphSidePanelLayout.sidesOnly() : new GlyphSidePanelLayout(model.tabs().size());
    }

    @Override
    public int width() {
        return layout().width();
    }

    @Override
    public int height() {
        return layout().height();
    }

    @Override
    public void draw(Canvas canvas, int left, int top, int mouseX, int mouseY) {
        GlyphSidePanelLayout layout = layout();
        for (FaceLabel label : FaceLabel.values()) {
            face(canvas, layout.face(label).move(left, top), sides.state(label), sides.neighbor(label), mouseX,
                    mouseY);
        }
        if (model == null) {
            return;
        }
        List<Glyph> tabs = model.tabs();
        for (int i = 0; i < tabs.size(); i++) {
            Rect tab = layout.tab(i).move(left, top);
            boolean selected = i == model.tab();
            canvas.glyphIn(tabs.get(i), tab.x(), tab.y(), tab.width(), tab.height(),
                    canvas.color(selected ? Color.ACCENT : Color.TEXT_MUTED));
            if (selected) {
                canvas.fill(tab.x() + 2, tab.bottom(), tab.right() - 2, tab.bottom() + 1, canvas.color(Color.ACCENT));
            }
        }
        action(canvas, layout.allOffButton().move(left, top), Glyph.ACTION_ALL_OFF, mouseX, mouseY);
        action(canvas, layout.copyButton().move(left, top), Glyph.ACTION_COPY, mouseX, mouseY);
        action(canvas, layout.resetButton().move(left, top), Glyph.ACTION_RESET, mouseX, mouseY);
        auto(canvas, layout.autoImportButton().move(left, top), FaceState.IMPORT, model.autoImport(), mouseX, mouseY);
        auto(canvas, layout.autoExportButton().move(left, top), FaceState.EXPORT, model.autoExport(), mouseX, mouseY);
    }

    /** The neighboring block filling a border in the state's color. */
    private static void face(Canvas canvas, Rect box, FaceState state, ItemStack neighbor, int mouseX, int mouseY) {
        if (!neighbor.isEmpty()) {
            canvas.itemIn(neighbor, box.x() + 1, box.y() + 1, box.width() - 2);
            canvas.nextLayer();
        }
        if (box.contains(mouseX, mouseY)) {
            canvas.fill(box.x() + 1, box.y() + 1, box.right() - 1, box.bottom() - 1, canvas.color(Color.HOVER));
        }
        // Two colors split the border: the first on the top and left, the second on the bottom and right.
        int first = state.firstColor();
        int second = state.secondColor();
        canvas.fill(box.x(), box.y(), box.right() - 1, box.y() + 1, first);
        canvas.fill(box.x(), box.y() + 1, box.x() + 1, box.bottom() - 1, first);
        canvas.fill(box.right() - 1, box.y(), box.right(), box.bottom() - 1, second);
        canvas.fill(box.x(), box.bottom() - 1, box.right(), box.bottom(), second);
    }

    /** An in or out switch: filled with its color when on, gray when off, inside a plain border. */
    private static void auto(Canvas canvas, Rect box, FaceState state, boolean on, int mouseX, int mouseY) {
        int color = (on ? state : FaceState.UNSET).firstColor();
        canvas.fill(box.x() + 2, box.y() + 2, box.right() - 2, box.bottom() - 2, color);
        if (box.contains(mouseX, mouseY)) {
            canvas.fill(box.x() + 2, box.y() + 2, box.right() - 2, box.bottom() - 2, canvas.color(Color.HOVER));
        }
        canvas.outline(box.x(), box.y(), box.width(), box.height(), canvas.color(Color.BORDER));
    }

    private static void action(Canvas canvas, Rect box, Glyph glyph, int mouseX, int mouseY) {
        Panels.button(canvas, box.x(), box.y(), box.width(), box.height(), box.contains(mouseX, mouseY), false);
        canvas.glyphIn(glyph, box.x(), box.y(), box.width(), box.height(), canvas.color(Color.TEXT));
    }

    @Override
    public boolean click(double x, double y, MouseKey key) {
        if (key != MouseKey.LEFT && key != MouseKey.RIGHT) {
            return false;
        }
        GlyphSidePanelLayout.Hit hit = layout().hit(x, y);
        switch (hit.part()) {
            case TAB -> model.selectTab(hit.index());
            case FACE -> sides.cycle(FaceLabel.values()[hit.index()], key == MouseKey.RIGHT);
            case ALL_OFF -> model.allOff();
            case COPY_TO_ALL -> model.copyToAll();
            case RESET -> model.reset();
            case AUTO_IMPORT -> model.toggleAutoImport();
            case AUTO_EXPORT -> model.toggleAutoExport();
            default -> {
                return false;
            }
        }
        return true;
    }

    @Override
    public List<Component> tooltip(int x, int y) {
        GlyphSidePanelLayout.Hit hit = layout().hit(x, y);
        return switch (hit.part()) {
            case FACE -> {
                FaceLabel face = FaceLabel.values()[hit.index()];
                List<Component> lines = new ArrayList<>();
                lines.add(Component.translatable("gui.barelycore.face." + face.name().toLowerCase(Locale.ROOT)));
                lines.add(Component.translatable("gui.barelycore.state." + sides.state(face).key()));
                ItemStack neighbor = sides.neighbor(face);
                if (!neighbor.isEmpty()) {
                    lines.add(neighbor.getHoverName());
                }
                yield lines;
            }
            case ALL_OFF -> name("all_off");
            case COPY_TO_ALL -> name("copy");
            case RESET -> name("reset");
            case AUTO_IMPORT -> name("auto_import");
            case AUTO_EXPORT -> name("auto_export");
            default -> List.of();
        };
    }

    private static List<Component> name(String action) {
        return List.of(Component.translatable("gui.barelycore.action." + action));
    }
}
