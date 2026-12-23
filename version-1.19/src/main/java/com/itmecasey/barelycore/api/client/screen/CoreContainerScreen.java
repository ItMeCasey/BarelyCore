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
import com.itmecasey.barelycore.internal.ScreenBase;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.Util;
import com.itmecasey.barelycore.internal.ThemeArt;
import com.itmecasey.barelycore.internal.ThemeStore;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import com.itmecasey.barelycore.internal.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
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
public abstract class CoreContainerScreen<M extends AbstractContainerMenu> extends ScreenBase<M>
        implements SidePanelHost {
    private final List<Supplier<Rect>> areas = new ArrayList<>();
    private CoreWidget pressed;
    private boolean windowOpen;
    /** When the title bar was last pressed, to tell a double click. */
    private long titleClick;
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
        }

        @Override
        public String key() {
            return CoreContainerScreen.this.getClass().getName();
        }
    });

    protected CoreContainerScreen(M menu, Inventory inventory, Component title, int width, int height) {
        super(menu, inventory, title);
        this.imageWidth = width;
        this.imageHeight = height;
        this.inventoryLabelY = height - 94;
    }

    /** The inside of this screen's settings menu, or null for none. Its button is at the left end of the title bar. */
    protected SidePanel.Content settings() {
        return null;
    }

    /** Pixels used beyond the panel's right edge, such as an upgrade strip, for windows that open on that side. */
    protected int rightExtra() {
        return 0;
    }

    @Override
    protected <T extends GuiEventListener & NarratableEntry> T addWidget(T widget) {
        mover.track(widget);
        return super.addWidget(widget);
    }

    @Override
    protected <T extends Renderable> T addRenderableOnly(T renderable) {
        mover.track(renderable);
        return super.addRenderableOnly(renderable);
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
        if (minecraft != null && minecraft.gameMode != null) {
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
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        updateWidgets();
        Popup popup = openPopup();
        watchWindow(popup);
        // Under an open popup nothing is hovered, so no tooltip or highlight shows through it.
        renderContents(graphics, popup == null ? mouseX : -1000, popup == null ? mouseY : -1000, partialTick);
        if (popup == null && !slotTooltipReplaced(mouseX, mouseY)) {
            renderTooltip(graphics, mouseX, mouseY);
        }
        drawOverlay(graphics, popup, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        Canvas canvas = Canvas.of(graphics);
        drawBackground(canvas, mouseX, mouseY, partialTick);
        canvas.finish();
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        Canvas canvas = Canvas.of(graphics);
        drawLabels(canvas, mouseX, mouseY);
        canvas.nextLayer();
        drawOver(canvas, mouseX, mouseY);
        canvas.finish();
    }

    private void drawOverlay(GuiGraphics graphics, Popup popup, int mouseX, int mouseY) {
        Canvas canvas = Canvas.of(graphics);
        if (popup != null) {
            // Above the items and everything a widget raised over them.
            canvas.nextLayer();
            canvas.nextLayer();
            popup.drawPopup(canvas, mouseX, mouseY);
        } else {
            for (GuiEventListener child : children()) {
                if (child instanceof HoverInfo info) {
                    canvas.tooltip(info.tooltip(mouseX, mouseY), mouseX, mouseY);
                }
            }
        }
        canvas.finish();
    }

    private void pressTitle(double x, double y) {
        long now = Util.getMillis();
        boolean twice = now - titleClick < 300;
        titleClick = twice ? 0 : now;
        mover.press(x, y, twice);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        Popup popup = openPopup();
        if (popup != null) {
            pressed = null;
            AbstractWidget inside = popup instanceof PopupWindow window ? window.widgetAt(mouseX, mouseY) : null;
            if (inside == null) {
                popup.clickPopup(mouseX, mouseY, MouseKeys.of(button));
                return true;
            }
            pressed = inside instanceof CoreWidget core ? core : null;
            setFocused(inside);
            inside.mouseClicked(mouseX, mouseY, button);
            return true;
        }
        GuiEventListener widget = getChildAt(mouseX, mouseY).orElse(null);
        pressed = widget instanceof CoreWidget core ? core : null;
        if (widget == null) {
            MouseKey key = MouseKeys.of(button);
            if (onClick(mouseX, mouseY, key)) {
                return true;
            }
            if (key == MouseKey.LEFT && onTitleBar(mouseX, mouseY)) {
                pressTitle(mouseX, mouseY);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        if (mover.drag(mouseX, mouseY)) {
            titleClick = 0;
            return true;
        }
        if (openPopup() instanceof PopupWindow window && window.dragTitle(mouseX, mouseY)) {
            return true;
        }
        return pressed != null ? pressed.mouseDragged(mouseX, mouseY, button, dx, dy)
                : super.mouseDragged(mouseX, mouseY, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (mover.release() || openPopup() instanceof PopupWindow window && window.releaseTitle()) {
            return true;
        }
        if (pressed != null) {
            pressed.mouseReleased(mouseX, mouseY, button);
            pressed = null;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    protected boolean wheelOnWidget(double x, double y, double amount) {
        Popup popup = openPopup();
        if (popup != null) {
            if (popup instanceof PopupWindow window && window.widgetAt(x, y) instanceof CoreWidget inside) {
                inside.mouseScrolled(x, y, 0.0, amount);
            } else {
                popup.scrollPopup(amount);
            }
            return true;
        }
        GuiEventListener widget = getChildAt(x, y).orElse(null);
        return widget instanceof CoreWidget core && core.mouseScrolled(x, y, 0.0, amount);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        boolean escape = keyCode == InputConstants.KEY_ESCAPE;
        Popup popup = openPopup();
        if (popup != null) {
            if (escape) {
                popup.close();
            } else if (popup instanceof PopupWindow && getFocused() != null) {
                getFocused().keyPressed(keyCode, scanCode, modifiers);
            }
            return true;
        }
        // While a text box has the keyboard, the inventory key is just a letter.
        if (getFocused() instanceof EditBox box && box.isFocused() && !escape) {
            box.keyPressed(keyCode, scanCode, modifiers);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int left, int top, int button) {
        return super.hasClickedOutside(mouseX, mouseY, left, top, button)
                && extraAreas().stream().noneMatch(area -> area.contains(mouseX, mouseY));
    }
}
