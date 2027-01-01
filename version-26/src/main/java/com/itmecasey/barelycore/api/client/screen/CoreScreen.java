package com.itmecasey.barelycore.api.client.screen;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.CoreWidget;
import com.itmecasey.barelycore.api.client.MouseKey;
import com.itmecasey.barelycore.api.client.MouseKeys;
import com.itmecasey.barelycore.api.client.Panels;
import com.itmecasey.barelycore.api.client.widget.ExtraArea;
import com.itmecasey.barelycore.api.client.widget.GlyphButton;
import com.itmecasey.barelycore.api.client.widget.HoverInfo;
import com.itmecasey.barelycore.api.client.widget.Popup;
import com.itmecasey.barelycore.api.client.widget.PopupWindow;
import com.itmecasey.barelycore.api.client.widget.SidePanel;
import com.itmecasey.barelycore.api.client.widget.ThemeButton;
import com.itmecasey.barelycore.api.gui.Glyph;
import com.itmecasey.barelycore.api.layout.Dock;
import com.itmecasey.barelycore.api.layout.Rect;
import com.itmecasey.barelycore.internal.ScreenMover;
import com.itmecasey.barelycore.internal.ThemeArt;
import com.itmecasey.barelycore.internal.ThemeStore;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * A themed screen with no inventory, for settings and information. It has the same panel, button column, close button,
 * popups, tooltips and title dragging as {@link CoreContainerScreen}.
 */
public abstract class CoreScreen extends Screen implements SidePanelHost {
    private int panelWidth;
    private int panelHeight;
    private int left;
    private int top;
    private boolean hasSettings;
    private CoreWidget pressed;
    private boolean windowOpen;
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
            return left;
        }

        @Override
        public int top() {
            return top;
        }

        @Override
        public int panelWidth() {
            return panelWidth;
        }

        @Override
        public int panelHeight() {
            return panelHeight;
        }

        @Override
        public int rightExtra() {
            return 0;
        }

        @Override
        public void shift(int dx, int dy) {
            left += dx;
            top += dy;
        }

        @Override
        public String key() {
            return CoreScreen.this.getClass().getName();
        }
    });

    protected CoreScreen(Component title, int width, int height) {
        super(title);
        this.panelWidth = width;
        this.panelHeight = height;
    }

    /** For a screen sized to the window: call in {@code init()}, before {@code super.init()}. */
    protected final void setPanelSize(int width, int height) {
        this.panelWidth = width;
        this.panelHeight = height;
    }

    /** The inside of this screen's settings menu, or null for none. */
    protected SidePanel.Content settings() {
        return null;
    }

    /** Add widgets here; {@link #panelLeft()} and {@link #panelTop()} are set. */
    protected void initWidgets() {
    }

    /** Push this frame's numbers into the widgets. */
    protected void updateWidgets() {
    }

    /** The panel and title; call super and draw on top. Screen coordinates. */
    protected void drawBackground(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        Panels.panel(canvas, left, top, panelWidth, panelHeight);
        ThemeArt.title(canvas, title, left + 8 + (hasSettings ? SidePanel.TOGGLE + Dock.GAP : 0), top + 6);
    }

    public final int panelLeft() {
        return left;
    }

    public final int panelTop() {
        return top;
    }

    public final int panelWidth() {
        return panelWidth;
    }

    public final int panelHeight() {
        return panelHeight;
    }

    public void moveTo(int x, int y) {
        mover.moveTo(x, y);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public List<Rect> extraAreas() {
        List<Rect> all = new ArrayList<>();
        for (GuiEventListener child : children()) {
            if (child instanceof ExtraArea panel) {
                all.addAll(panel.areas());
            }
        }
        return all;
    }

    @Override
    protected <T extends GuiEventListener & NarratableEntry> T addWidget(T widget) {
        mover.track(widget);
        return super.addWidget(widget);
    }

    @Override
    protected void removeWidget(GuiEventListener widget) {
        mover.untrack(widget);
        super.removeWidget(widget);
    }

    @Override
    protected <T extends Renderable> T addRenderableOnly(T renderable) {
        mover.track(renderable);
        return super.addRenderableOnly(renderable);
    }

    @Override
    protected void init() {
        mover.clear();
        ThemeStore.opened();
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2;
        mover.restore();
        int headerY = top + 4;
        int closeX = left + panelWidth - GlyphButton.SIZE - 3;
        SidePanel.Content settings = settings();
        hasSettings = settings != null;
        if (hasSettings) {
            Dock window = Dock.beside(left, panelWidth, 0, settings.width(), SidePanel.TOGGLE);
            Dock dock = new Dock(window.left(), left + 4, window.windowX());
            addRenderableWidget(new SidePanel(dock, headerY, top, Glyph.MENU,
                    Component.translatable("gui.barelycore.settings"), settings));
        }
        addRenderableWidget(new ThemeButton(closeX - Dock.GAP - GlyphButton.SIZE, headerY, GlyphButton.SIZE));
        addRenderableWidget(GlyphButton.plain(closeX, headerY, GlyphButton.SIZE,
                Glyph.MODE_BLOCKED, () -> false, this::onClose, Component.translatable("gui.barelycore.close")));
        initWidgets();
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
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        drawBackground(Canvas.of(graphics), mouseX, mouseY, partialTick);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        updateWidgets();
        Popup popup = openPopup();
        watchWindow(popup);
        super.extractRenderState(graphics, popup == null ? mouseX : -1000, popup == null ? mouseY : -1000,
                partialTick);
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
        if (widget == null && MouseKeys.of(event.button()) == MouseKey.LEFT
                && mover.onTitleBar(event.x(), event.y())) {
            mover.press(event.x(), event.y(), doubleClick);
            return true;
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
        return super.keyPressed(event);
    }
}
