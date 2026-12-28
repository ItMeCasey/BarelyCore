package com.itmecasey.barelycore.api.client;

import com.mojang.blaze3d.platform.InputConstants;
import java.lang.reflect.Field;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;

/**
 * Turns this version's button numbers into {@link MouseKey} and exposes version-safe mouse helpers.
 * Minecraft 26.3 renumbered mouse buttons (left 1, middle 2, right 3) and stopped updating
 * {@link MouseHandler#isLeftPressed()} while a screen is open. Button numbers are resolved at runtime
 * so combined jars built against one version work on every version.
 */
public final class MouseKeys {
    private static int left = -1;
    private static int right = -1;
    private static int middle = -1;
    private static Field activeButtonField;
    private static boolean activeButtonLookedUp;

    private MouseKeys() {
    }

    public static int leftButton() {
        if (left < 0) {
            left = resolve("key.mouse.left", InputConstants.MOUSE_BUTTON_LEFT);
        }
        return left;
    }

    public static int rightButton() {
        if (right < 0) {
            right = resolve("key.mouse.right", InputConstants.MOUSE_BUTTON_RIGHT);
        }
        return right;
    }

    public static int middleButton() {
        if (middle < 0) {
            middle = resolve("key.mouse.middle", InputConstants.MOUSE_BUTTON_MIDDLE);
        }
        return middle;
    }

    private static int resolve(String name, int fallback) {
        try {
            InputConstants.Key key = InputConstants.getKey(name);
            if (key != null && !key.equals(InputConstants.UNKNOWN)) {
                return key.getValue();
            }
        } catch (RuntimeException ignored) {
        }
        return fallback;
    }

    public static boolean isLeft(int button) {
        return button == leftButton();
    }

    public static boolean isRight(int button) {
        return button == rightButton();
    }

    public static boolean isMiddle(int button) {
        return button == middleButton();
    }

    public static MouseKey of(int button) {
        if (isLeft(button)) {
            return MouseKey.LEFT;
        }
        if (isRight(button)) {
            return MouseKey.RIGHT;
        }
        return isMiddle(button) ? MouseKey.MIDDLE : MouseKey.OTHER;
    }

    /** Whether the left mouse button is held down right now, including while a screen is open on 26.3+. */
    public static boolean isLeftDown() {
        return isButtonDown(leftButton(), true);
    }

    /** Whether the right mouse button is held down right now, including while a screen is open on 26.3+. */
    public static boolean isRightDown() {
        return isButtonDown(rightButton(), false);
    }

    private static boolean isButtonDown(int targetButton, boolean leftFallback) {
        Minecraft game = Minecraft.getInstance();
        if (game == null || game.mouseHandler == null) {
            return false;
        }
        MouseHandler handler = game.mouseHandler;
        // On 26.3+, MouseHandler.isLeftPressed()/isRightPressed() stay false while a screen is open.
        // MouseHandler.activeButton (set on press, cleared on release) tracks the real button state.
        Field field = findActiveButton(handler);
        if (field != null) {
            try {
                Object active = field.get(handler);
                return active instanceof MouseButtonInfo info && info.button() == targetButton;
            } catch (IllegalAccessException | RuntimeException ignored) {
            }
        }
        return leftFallback ? handler.isLeftPressed() : handler.isRightPressed();
    }

    private static Field findActiveButton(MouseHandler handler) {
        if (!activeButtonLookedUp) {
            activeButtonLookedUp = true;
            try {
                Field f = handler.getClass().getDeclaredField("activeButton");
                f.setAccessible(true);
                activeButtonField = f;
            } catch (ReflectiveOperationException | RuntimeException ignored) {
            }
        }
        return activeButtonField;
    }

    /** Converts this version's button number to legacy numbering (0 left, 1 right, 2 middle). */
    public static int toLegacy(int button) {
        if (isLeft(button)) {
            return 0;
        }
        if (isRight(button)) {
            return 1;
        }
        return isMiddle(button) ? 2 : button;
    }

    /** Converts legacy numbering (0 left, 1 right, 2 middle) to this version's button number. */
    public static int fromLegacy(int button) {
        return switch (button) {
            case 0 -> leftButton();
            case 1 -> rightButton();
            case 2 -> middleButton();
            default -> button;
        };
    }
}
