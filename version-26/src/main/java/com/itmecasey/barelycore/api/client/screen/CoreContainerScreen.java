package com.itmecasey.barelycore.api.client.screen;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.MouseKey;
import com.itmecasey.barelycore.api.client.MouseKeys;
import com.itmecasey.barelycore.api.client.Panels;
import com.itmecasey.barelycore.api.client.widget.HoverInfo;
import com.itmecasey.barelycore.api.client.widget.SidePanel;
import com.itmecasey.barelycore.api.layout.Rect;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import com.itmecasey.barelycore.internal.ThemeStore;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;

/**
 * A container screen written against {@link Canvas}. It draws the themed panel and slot frames, shows
 * {@link HoverInfo} tooltips, keeps clicks on side panels from dropping the carried stack and tells recipe viewers
 * what lies outside the panel. Override {@link #initWidgets}, {@link #drawBackground}, {@link #drawLabels},
 * {@link #updateWidgets} and {@link #onClick} instead of this version's methods.
 */
public abstract class CoreContainerScreen<M extends AbstractContainerMenu> extends AbstractContainerScreen<M>
        implements SidePanelHost {
    private final List<Supplier<Rect>> areas = new ArrayList<>();

    protected CoreContainerScreen(M menu, Inventory inventory, Component title, int width, int height) {
        super(menu, inventory, title, width, height);
    }

    /** Add widgets here; {@link #panelLeft()} and {@link #panelTop()} are set. */
    protected void initWidgets() {
    }

    /** Push this frame's numbers into the widgets. */
    protected void updateWidgets() {
    }

    /** The panel and slot frames; call super and draw on top. Screen coordinates. */
    protected void drawBackground(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        Panels.raised(canvas, leftPos, topPos, imageWidth, imageHeight);
        for (Slot slot : menu.slots) {
            if (slot.isActive()) {
                Panels.slot(canvas, leftPos + slot.x - 1, topPos + slot.y - 1);
            }
        }
    }

    /** The title; coordinates are relative to the panel. */
    protected void drawLabels(Canvas canvas, int mouseX, int mouseY) {
        canvas.text(title, titleLabelX, titleLabelY, canvas.color(Color.TEXT));
    }

    /** A click no widget used, before the slots see it. */
    protected boolean onClick(double x, double y, MouseKey key) {
        return false;
    }

    public final int panelLeft() {
        return leftPos;
    }

    public final int panelTop() {
        return topPos;
    }

    public final int panelWidth() {
        return imageWidth;
    }

    public final int panelHeight() {
        return imageHeight;
    }

    /** Sends a menu button number to the server, where {@code clickMenuButton} receives it. */
    public void sendButton(int id) {
        if (minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }
    }

    /** Counts an area outside the panel as part of the screen, such as an upgrade strip that is not a widget. */
    protected void addExtraArea(Supplier<Rect> area) {
        areas.add(area);
    }

    @Override
    public List<Rect> extraAreas() {
        List<Rect> all = new ArrayList<>();
        for (Supplier<Rect> area : areas) {
            all.add(area.get());
        }
        for (GuiEventListener child : children()) {
            if (child instanceof SidePanel panel) {
                all.addAll(panel.areas());
            }
        }
        return all;
    }

    @Override
    public List<GhostTarget> ghostTargets() {
        List<GhostTarget> targets = new ArrayList<>();
        for (GuiEventListener child : children()) {
            if (child instanceof GhostTarget target) {
                targets.add(target);
            }
        }
        return targets;
    }

    @Override
    protected void init() {
        super.init();
        areas.clear();
        ThemeStore.reload();
        initWidgets();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        updateWidgets();
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        Canvas canvas = Canvas.of(graphics);
        for (GuiEventListener child : children()) {
            if (child instanceof HoverInfo info) {
                canvas.tooltip(info.tooltip(mouseX, mouseY), mouseX, mouseY);
            }
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        drawBackground(Canvas.of(graphics), mouseX, mouseY, partialTick);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        drawLabels(Canvas.of(graphics), mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        boolean onWidget = getChildAt(event.x(), event.y()).isPresent();
        return !onWidget && onClick(event.x(), event.y(), MouseKeys.of(event.button()))
                || super.mouseClicked(event, doubleClick);
    }

    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int left, int top) {
        return super.hasClickedOutside(mouseX, mouseY, left, top)
                && extraAreas().stream().noneMatch(area -> area.contains(mouseX, mouseY));
    }
}
