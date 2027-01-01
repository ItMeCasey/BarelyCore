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
import com.itmecasey.barelycore.internal.PlainScreenBase;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.Util;
import com.itmecasey.barelycore.internal.ThemeArt;
import com.itmecasey.barelycore.internal.ThemeStore;
import java.util.ArrayList;
import java.util.List;
import com.itmecasey.barelycore.internal.GuiGraphics;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.network.chat.Component;

/**
 * A themed screen with no inventory, for settings and information. It has the same panel, button column, close button,
 * popups, tooltips and title dragging as {@link CoreContainerScreen}.
 */
public abstract class CoreScreen extends PlainScreenBase implements SidePanelHost {
    private int panelWidth;
    private int panelHeight;
    private int left;
    private int top;
    private boolean hasSettings;
    private CoreWidget pressed;
    private boolean windowOpen;
    /** When the title bar was last pressed, to tell a double click. */
    private long titleClick;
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
    protected void drawPanel(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        Canvas canvas = Canvas.of(graphics);
        drawBackground(canvas, mouseX, mouseY, partialTick);
        canvas.finish();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        updateWidgets();
        Popup popup = openPopup();
        watchWindow(popup);
        super.render(graphics, popup == null ? mouseX : -1000, popup == null ? mouseY : -1000, partialTick);
        drawOverlay(graphics, popup, mouseX, mouseY);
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
        if (widget == null && MouseKeys.of(button) == MouseKey.LEFT && mover.onTitleBar(mouseX, mouseY)) {
            pressTitle(mouseX, mouseY);
            return true;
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
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

}
