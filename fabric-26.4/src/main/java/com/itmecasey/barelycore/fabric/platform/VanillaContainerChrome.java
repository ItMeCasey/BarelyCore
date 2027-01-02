package com.itmecasey.barelycore.fabric.platform;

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
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;

/**
 * Adds BarelyCore's theme/mode button, close button, and title-bar dragging to vanilla container screens
 * on Fabric when Restyle Vanilla is active.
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

    static void init(Screen raw) {
        if (!active(raw)) {
            return;
        }
        AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) raw;
        ContainerChromeAccessor access = (ContainerChromeAccessor) screen;
        ScreenMover mover = moverFor(screen);
        mover.clear();
        int oldLeft = access.barelycore$leftPos();
        int oldTop = access.barelycore$topPos();
        mover.restore();
        int dx = access.barelycore$leftPos() - oldLeft;
        int dy = access.barelycore$topPos() - oldTop;
        var widgets = Screens.getWidgets(screen);
        for (var widget : widgets) {
            mover.track(widget);
            if (dx != 0 || dy != 0) {
                widget.setX(widget.getX() + dx);
                widget.setY(widget.getY() + dy);
            }
        }
        int headerY = access.barelycore$topPos() + 4;
        int closeX = access.barelycore$leftPos() + access.barelycore$imageWidth() - GlyphButton.SIZE - 3;
        ThemeButton themeButton = new ThemeButton(closeX - Dock.GAP - GlyphButton.SIZE, headerY, GlyphButton.SIZE);
        GlyphButton closeButton = GlyphButton.plain(closeX, headerY, GlyphButton.SIZE,
                Glyph.MODE_BLOCKED, () -> false, screen::onClose, Component.translatable("gui.barelycore.close"));
        mover.track(themeButton);
        mover.track(closeButton);
        widgets.add(themeButton);
        widgets.add(closeButton);

        ScreenMouseEvents.allowMouseClick(screen).register((s, event) -> {
            if (active(s) && MouseKeys.isLeft(event.button()) && mover.onTitleBar(event.x(), event.y())) {
                mover.press(event.x(), event.y(), false);
            }
            return true;
        });
        ScreenMouseEvents.allowMouseDrag(screen).register((s, event, dxMouse, dyMouse) -> {
            if (active(s) && mover.drag(event.x(), event.y())) {
                return false;
            }
            return true;
        });
        ScreenMouseEvents.allowMouseRelease(screen).register((s, event) -> {
            mover.release();
            return true;
        });
    }
}
