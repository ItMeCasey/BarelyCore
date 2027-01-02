package com.itmecasey.barelycore.forge.platform;

import com.itmecasey.barelycore.api.client.MouseKeys;
import com.itmecasey.barelycore.api.client.screen.CoreContainerScreen;
import com.itmecasey.barelycore.api.client.widget.GlyphButton;
import com.itmecasey.barelycore.api.client.widget.ThemeButton;
import com.itmecasey.barelycore.api.gui.Glyph;
import com.itmecasey.barelycore.api.layout.Dock;
import com.itmecasey.barelycore.internal.AppearanceStore;
import com.itmecasey.barelycore.internal.ScreenMover;
import com.itmecasey.barelycore.mixin.ContainerChromeAccessor;
import java.util.WeakHashMap;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.event.ScreenEvent;

/**
 * Adds BarelyCore's theme/mode button, close button, and title-bar dragging to vanilla container screens
 * when Restyle Vanilla is active.
 */
final class VanillaContainerChrome {
    private static final WeakHashMap<AbstractContainerScreen<?>, ScreenMover> MOVERS = new WeakHashMap<>();

    private VanillaContainerChrome() {
    }

    private static boolean active(Screen screen) {
        var look = AppearanceStore.get();
        return look.restyleVanilla() && !look.vanilla()
                && screen instanceof AbstractContainerScreen<?>
                && !(screen instanceof CoreContainerScreen<?>);
    }

    private static ScreenMover moverFor(AbstractContainerScreen<?> screen) {
        return MOVERS.computeIfAbsent(screen, s -> new ScreenMover(new ScreenMover.Target() {
            private final ContainerChromeAccessor access = (ContainerChromeAccessor) s;

            @Override
            public int screenWidth() {
                return s.width;
            }

            @Override
            public int screenHeight() {
                return s.height;
            }

            @Override
            public int left() {
                return access.barelycore$leftPos();
            }

            @Override
            public int top() {
                return access.barelycore$topPos();
            }

            @Override
            public int panelWidth() {
                return access.barelycore$imageWidth();
            }

            @Override
            public int panelHeight() {
                return access.barelycore$imageHeight();
            }

            @Override
            public int rightExtra() {
                return 0;
            }

            @Override
            public void shift(int dx, int dy) {
                access.barelycore$setLeftPos(access.barelycore$leftPos() + dx);
                access.barelycore$setTopPos(access.barelycore$topPos() + dy);
            }

            @Override
            public String key() {
                return s.getClass().getName();
            }
        }));
    }

    static void init(ScreenEvent.Init.Post event) {
        if (!active(event.getScreen())) {
            return;
        }
        AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) event.getScreen();
        ContainerChromeAccessor access = (ContainerChromeAccessor) screen;
        ScreenMover mover = moverFor(screen);
        mover.clear();
        int oldLeft = access.barelycore$leftPos();
        int oldTop = access.barelycore$topPos();
        mover.restore();
        int dx = access.barelycore$leftPos() - oldLeft;
        int dy = access.barelycore$topPos() - oldTop;
        for (var listener : event.getListenersList()) {
            mover.track(listener);
            if ((dx != 0 || dy != 0) && listener instanceof net.minecraft.client.gui.layouts.LayoutElement element) {
                element.setX(element.getX() + dx);
                element.setY(element.getY() + dy);
            }
        }
        int headerY = access.barelycore$topPos() + 4;
        int closeX = access.barelycore$leftPos() + access.barelycore$imageWidth() - GlyphButton.SIZE - 3;
        ThemeButton themeButton = new ThemeButton(closeX - Dock.GAP - GlyphButton.SIZE, headerY, GlyphButton.SIZE);
        GlyphButton closeButton = GlyphButton.plain(closeX, headerY, GlyphButton.SIZE,
                Glyph.MODE_BLOCKED, () -> false, screen::onClose, Component.translatable("gui.barelycore.close"));
        mover.track(themeButton);
        mover.track(closeButton);
        event.addListener(themeButton);
        event.addListener(closeButton);
    }

    private static boolean doubleClick(double x, double y) {
        long now = System.currentTimeMillis();
        boolean isDouble = now - lastClickTime < 280 && Math.abs(x - lastClickX) < 6 && Math.abs(y - lastClickY) < 6;
        lastClickTime = isDouble ? 0L : now;
        lastClickX = x;
        lastClickY = y;
        return isDouble;
    }

    private static long lastClickTime;
    private static double lastClickX;
    private static double lastClickY;

    static void mousePressed(ScreenEvent.MouseButtonPressed.Pre event) {
        if (!active(event.getScreen()) || !MouseKeys.isLeft(event.getButton())) {
            return;
        }
        ScreenMover mover = MOVERS.get(event.getScreen());
        if (mover != null && mover.onTitleBar(event.getMouseX(), event.getMouseY())) {
            mover.press(event.getMouseX(), event.getMouseY(), doubleClick(event.getMouseX(), event.getMouseY()));
        }
    }

    static boolean mouseDragged(ScreenEvent.MouseDragged.Pre event) {
        if (!active(event.getScreen())) {
            return false;
        }
        ScreenMover mover = MOVERS.get(event.getScreen());
        return mover != null && mover.drag(event.getMouseX(), event.getMouseY());
    }

    static void mouseReleased(ScreenEvent.MouseButtonReleased.Pre event) {
        ScreenMover mover = MOVERS.get(event.getScreen());
        if (mover != null) {
            mover.release();
        }
    }
}
