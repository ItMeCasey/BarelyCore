package com.itmecasey.barelycore.api.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

/**
 * Turns this version's button numbers into {@link MouseKey} and exposes version-safe mouse helpers.
 * Button numbers are resolved at runtime so combined jars built against one version work on every version.
 */
public final class MouseKeys {
    private static int left = -1;
    private static int right = -1;
    private static int middle = -1;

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

    /** Whether the left mouse button is held down right now, including while a screen is open. */
    public static boolean isLeftDown() {
        return isButtonDown(leftButton(), true);
    }

    /** Whether the right mouse button is held down right now, including while a screen is open. */
    public static boolean isRightDown() {
        return isButtonDown(rightButton(), false);
    }

    private static boolean isButtonDown(int targetButton, boolean leftFallback) {
        Minecraft game = Minecraft.getInstance();
        if (game == null || game.mouseHandler == null) {
            return false;
        }
        // On 1.19.2-1.21.1, MouseHandler.isLeftPressed()/isRightPressed() stay false while a screen is open.
        if (game.getWindow() != null) {
            long handle = game.getWindow().getWindow();
            if (handle != 0L) {
                return GLFW.glfwGetMouseButton(handle, targetButton) == GLFW.GLFW_PRESS;
            }
        }
        return leftFallback ? game.mouseHandler.isLeftPressed() : game.mouseHandler.isRightPressed();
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
