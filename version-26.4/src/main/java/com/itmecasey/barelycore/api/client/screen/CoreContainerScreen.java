package com.itmecasey.barelycore.api.client.screen;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.CoreWidget;
import com.itmecasey.barelycore.api.client.MouseKey;
import com.itmecasey.barelycore.api.client.MouseKeys;
import com.itmecasey.barelycore.api.client.Panels;
import com.itmecasey.barelycore.api.client.widget.GlyphButton;
import com.itmecasey.barelycore.api.client.widget.HoverInfo;
import com.itmecasey.barelycore.api.client.widget.Popup;
import com.itmecasey.barelycore.api.client.widget.PopupWindow;
import com.itmecasey.barelycore.api.client.widget.SidePanel;
import com.itmecasey.barelycore.api.client.widget.ThemeButton;
import com.itmecasey.barelycore.api.gui.Glyph;
import com.itmecasey.barelycore.api.layout.Dock;
import com.itmecasey.barelycore.api.client.widget.ExtraArea;
import com.itmecasey.barelycore.api.layout.Rect;
import com.itmecasey.barelycore.internal.ScreenMover;
import com.itmecasey.barelycore.internal.ThemeArt;
import com.itmecasey.barelycore.internal.ThemeStore;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.components.inventory.SlotGroup;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;

/**
 * A container screen written against {@link Canvas}. It draws the themed panel and slot frames, shows
 * {@link HoverInfo} tooltips, keeps clicks on side panels from dropping the carried stack and tells recipe viewers
 * what lies outside the panel. The player can drag it by its title; double clicking the title puts it back.
 *
 * <p>Moving shifts every widget with {@code setX} and {@code setY}, so a widget that keeps coordinates of its own must
 * override those. Override {@link #initWidgets}, {@link #drawBackground}, {@link #drawLabels},
 * {@link #updateWidgets} and {@link #onClick} instead of this version's methods.
 */
public abstract class CoreContainerScreen<M extends AbstractContainerMenu> extends AbstractContainerScreen<M>
        implements SidePanelHost {
    private final List<Supplier<Rect>> areas = new ArrayList<>();
    private CoreWidget pressed;
    private boolean windowOpen;
    private boolean hasSettings;
    private final ScreenMover mover = new ScreenMover(new ScreenMover.Target() {
        @Override
        public int screenWidth() {
            return width;
        }

        @Override
        public int screenHeight() {
            return height;
        }

        @Override
        public int left() {
            return leftPos;
        }

        @Override
        public int top() {
            return topPos;
        }

        @Override
        public int panelWidth() {
            return imageWidth;
        }

        @Override
        public int panelHeight() {
            return imageHeight;
        }

        @Override
        public int rightExtra() {
            return CoreContainerScreen.this.rightExtra();
        }

        @Override
        public void shift(int dx, int dy) {
            leftPos += dx;
            topPos += dy;
            updateScreenPositions();
        }

        @Override
        public String key() {
            return CoreContainerScreen.this.getClass().getName();
        }
    });

    protected CoreContainerScreen(M menu, Inventory inventory, Component title, int width, int height) {
        super(menu, inventory, title, width, height);
    }

    /** The contents of the optional settings menu in the title bar. */
    protected SidePanel.Content settings() {
        return null;
    }

    /** Pixels used beyond the panel's right edge, such as an upgrade strip, for windows that open on that side. */
    protected int rightExtra() {
        return 0;
    }

    @Override
    protected <T extends GuiEventListener & NarratableEntry> T addWidget(T widget) {
        if (!(widget instanceof SlotGroup)) {
            mover.track(widget);
        }
        return super.addWidget(widget);
    }

    /** Moves the screen and everything on it; the position is kept on screen. */
    public void moveTo(int left, int top) {
        mover.moveTo(left, top);
    }

    /** The title bar, unless a slot is there or a stack is being carried. */
    private boolean onTitleBar(double x, double y) {
        if (!mover.onTitleBar(x, y) || !menu.getCarried().isEmpty()) {
            return false;
        }
        for (Slot slot : menu.slots) {
            if (slot.isActive() && x >= leftPos + slot.x - 1 && x < leftPos + slot.x + 17
                    && y >= topPos + slot.y - 1 && y < topPos + slot.y + 17) {
                return false;
            }
        }
        return true;
    }

    /** Add widgets here; {@link #panelLeft()} and {@link #panelTop()} are set. */
    protected void initWidgets() {
    }

    /** Push this frame's numbers into the widgets. */
    protected void updateWidgets() {
    }

    /** The panel and slot frames; call super and draw on top. Screen coordinates. */
    protected void drawBackground(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        Panels.panel(canvas, leftPos, topPos, imageWidth, imageHeight);
        for (Slot slot : menu.slots) {
            if (slot.isActive()) {
                Panels.slot(canvas, leftPos + slot.x - 1, topPos + slot.y - 1);
            }
        }
    }

    /** The title; coordinates are relative to the panel. */
    protected void drawLabels(Canvas canvas, int mouseX, int mouseY) {
        ThemeArt.title(canvas, title, titleLabelX + (hasSettings ? SidePanel.TOGGLE + Dock.GAP : 0), titleLabelY);
    }

    /** Over the items in the slots, such as an amount or a mark on a slot; coordinates are relative to the panel. */
    protected void drawOver(Canvas canvas, int mouseX, int mouseY) {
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
            if (child instanceof ExtraArea panel) {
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

    /** Whether a widget shows its own tooltip here instead of that of the item in the slot. */
    private boolean slotTooltipReplaced(int mouseX, int mouseY) {
        for (GuiEventListener child : children()) {
            if (child instanceof HoverInfo info && info.replacesSlotTooltip() && !info.tooltip(mouseX, mouseY).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    /** The keyboard goes back to the screen when a window over it closes. */
    private void watchWindow(Popup popup) {
        boolean open = popup instanceof PopupWindow;
        if (windowOpen != open) {
            setFocused(null);
            windowOpen = open;
        }
    }

    private Popup openPopup() {
        for (GuiEventListener child : children()) {
            if (child instanceof Popup popup && popup.isOpen()) {
                return popup;
            }
        }
        return null;
    }

    @Override
    protected void init() {
        mover.clear();
        super.init();
        areas.clear();
        ThemeStore.opened();
        mover.restore();
        int headerY = topPos + 4;
        int closeX = leftPos + imageWidth - GlyphButton.SIZE - 3;
        SidePanel.Content settings = settings();
        hasSettings = settings != null;
        if (hasSettings) {
            Dock window = Dock.beside(leftPos, imageWidth, rightExtra(), settings.width(), SidePanel.TOGGLE);
            Dock dock = new Dock(window.left(), leftPos + 4, window.windowX());
            addRenderableWidget(new SidePanel(dock, headerY, topPos, Glyph.MENU,
                    Component.translatable("gui.barelycore.settings"), settings));
        }
        addRenderableWidget(new ThemeButton(closeX - Dock.GAP - GlyphButton.SIZE, headerY, GlyphButton.SIZE));
        addRenderableWidget(GlyphButton.plain(closeX, headerY, GlyphButton.SIZE,
                Glyph.MODE_BLOCKED, () -> false, this::onClose, Component.translatable("gui.barelycore.close")));
        initWidgets();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        updateWidgets();
        Popup popup = openPopup();
        watchWindow(popup);
        // Under an open popup nothing is hovered, so no tooltip or highlight shows through it.
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        if (popup == null) {
            super.extractRenderState(graphics);
        } else {
            graphics.extractWithoutMouse(() -> super.extractRenderState(graphics));
        }
        Canvas canvas = Canvas.of(graphics);
        if (popup != null) {
            canvas.nextLayer();
            popup.drawPopup(canvas, mouseX, mouseY);
            return;
        }
        for (GuiEventListener child : children()) {
            if (child instanceof HoverInfo info) {
                canvas.tooltip(info.tooltip(mouseX, mouseY), mouseX, mouseY);
            }
        }
    }

    /** Vanilla's slot widgets, except that a widget may show its own tooltip over them. */
    @Override
    protected void updateSlotWidgets() {
        var tooltips = new SlotWidget.TooltipProvider.WithDefaultFilledSlot(minecraft) {
            @Override
            public Tooltip forSlot(Slot slot) {
                return slotTooltipReplaced(leftPos + slot.x + 8, topPos + slot.y + 8) ? null : super.forSlot(slot);
            }
        };
        List<SlotWidget> widgets = new ArrayList<>();
        for (Slot slot : menu.slots) {
            widgets.add(new SlotWidget(slot, minecraft, imageWidth, leftPos, topPos, tooltips));
        }
        setSlotWidgets(widgets);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        drawBackground(Canvas.of(graphics), graphics.mouseX(), graphics.mouseY(), graphics.partialTicks());
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        drawLabels(Canvas.of(graphics), graphics.mouseX(), graphics.mouseY());
    }

    @Override
    protected void extractSlots(GuiGraphicsExtractor graphics) {
        super.extractSlots(graphics);
        Canvas canvas = Canvas.of(graphics);
        canvas.nextLayer();
        graphics.pose().pushMatrix();
        graphics.pose().translate(leftPos, topPos);
        drawOver(canvas, graphics.mouseX(), graphics.mouseY());
        graphics.pose().popMatrix();
    }

    /** Slots are widgets on this version; the screen's own widgets come before them, as they did before. */
    @Override
    public Optional<GuiEventListener> getChildAt(double x, double y) {
        for (GuiEventListener child : children()) {
            if (!(child instanceof SlotGroup) && child.isMouseOver(x, y)) {
                return Optional.of(child);
            }
        }
        return super.getChildAt(x, y);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        Popup popup = openPopup();
        if (popup != null) {
            pressed = null;
            AbstractWidget inside = popup instanceof PopupWindow window ? window.widgetAt(event.x(), event.y()) : null;
            if (inside == null) {
                popup.clickPopup(event.x(), event.y(), MouseKeys.of(event.button()));
                return true;
            }
            pressed = inside instanceof CoreWidget core ? core : null;
            setFocused(inside);
            inside.mouseClicked(event, doubleClick);
            return true;
        }
        GuiEventListener widget = getChildAt(event.x(), event.y()).orElse(null);
        pressed = widget instanceof CoreWidget core ? core : null;
        if (widget == null || widget instanceof SlotGroup) {
            MouseKey key = MouseKeys.of(event.button());
            if (onClick(event.x(), event.y(), key)) {
                return true;
            }
            if (key == MouseKey.LEFT && onTitleBar(event.x(), event.y())) {
                mover.press(event.x(), event.y(), doubleClick);
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (mover.drag(event.x(), event.y())) {
            return true;
        }
        if (openPopup() instanceof PopupWindow window && window.dragTitle(event.x(), event.y())) {
            return true;
        }
        return pressed != null ? pressed.mouseDragged(event, dx, dy) : super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (mover.release() || openPopup() instanceof PopupWindow window && window.releaseTitle()) {
            return true;
        }
        if (pressed != null) {
            pressed.mouseReleased(event);
            pressed = null;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        Popup popup = openPopup();
        if (popup != null) {
            AbstractWidget inside = popup instanceof PopupWindow window ? window.widgetAt(x, y) : null;
            if (inside != null) {
                inside.mouseScrolled(x, y, scrollX, scrollY);
            } else {
                popup.scrollPopup(scrollY);
            }
            return true;
        }
        GuiEventListener widget = getChildAt(x, y).orElse(null);
        return widget != null && widget.mouseScrolled(x, y, scrollX, scrollY)
                || super.mouseScrolled(x, y, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        Popup popup = openPopup();
        if (popup != null) {
            if (event.isEscape()) {
                popup.close();
            } else if (popup instanceof PopupWindow && getFocused() != null) {
                getFocused().keyPressed(event);
            }
            return true;
        }
        // While a text box has the keyboard, the inventory key is just a letter.
        if (getFocused() instanceof EditBox box && box.isFocused() && !event.isEscape()) {
            box.keyPressed(event);
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY) {
        return super.hasClickedOutside(mouseX, mouseY)
                && extraAreas().stream().noneMatch(area -> area.contains(mouseX, mouseY));
    }
}
