package com.itmecasey.barelycore.api.client;

import com.itmecasey.barelycore.internal.KeyState;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.Locale;

/**
 * Version-safe keyboard key checks and GLFW/SDL translation.
 * On Minecraft 1.19.2-1.19.4, key codes are already GLFW codes so {@link #toLegacyGlfw} and {@link #fromLegacyGlfw}
 * are identity operations.
 */
public final class KeyCodes {
    private KeyCodes() {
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

    /** Whether this runtime uses SDL scancodes (Minecraft 26.3+) instead of GLFW key codes. */
    public static boolean isSdl() {
        return false;
    }

    /** Resolves a key name (either full {@code "key.keyboard.enter"} or short {@code "enter"}) to this version's code, or -1. */
    public static int codeOf(String name) {
        if (name == null || name.isBlank()) {
            return -1;
        }
        String normalized = name.strip().toLowerCase(Locale.ROOT);
        if (!normalized.startsWith("key.")) {
            normalized = "key.keyboard." + normalized;
        }
        return resolve(normalized, -1);
    }

    public static boolean isKey(int key, String name) {
        int target = codeOf(name);
        return target >= 0 && key == target;
    }

    public static boolean isEscape(int key) {
        return key == resolve("key.keyboard.escape", InputConstants.KEY_ESCAPE);
    }

    public static boolean isEnter(int key) {
        return key == resolve("key.keyboard.enter", InputConstants.KEY_RETURN)
                || key == resolve("key.keyboard.keypad.enter", InputConstants.KEY_NUMPADENTER);
    }

    public static boolean isBackspace(int key) {
        return key == resolve("key.keyboard.backspace", InputConstants.KEY_BACKSPACE);
    }

    public static boolean isDelete(int key) {
        return key == resolve("key.keyboard.delete", InputConstants.KEY_DELETE);
    }

    public static boolean isTab(int key) {
        return key == resolve("key.keyboard.tab", InputConstants.KEY_TAB);
    }

    public static boolean isSpace(int key) {
        return key == resolve("key.keyboard.space", InputConstants.KEY_SPACE);
    }

    public static boolean isLeft(int key) {
        return key == resolve("key.keyboard.left", InputConstants.KEY_LEFT);
    }

    public static boolean isRight(int key) {
        return key == resolve("key.keyboard.right", InputConstants.KEY_RIGHT);
    }

    public static boolean isUp(int key) {
        return key == resolve("key.keyboard.up", InputConstants.KEY_UP);
    }

    public static boolean isDown(int key) {
        return key == resolve("key.keyboard.down", InputConstants.KEY_DOWN);
    }

    public static boolean isHome(int key) {
        return key == resolve("key.keyboard.home", InputConstants.KEY_HOME);
    }

    public static boolean isEnd(int key) {
        return key == resolve("key.keyboard.end", InputConstants.KEY_END);
    }

    public static boolean isPageUp(int key) {
        return key == resolve("key.keyboard.page.up", InputConstants.KEY_PAGEUP);
    }

    public static boolean isPageDown(int key) {
        return key == resolve("key.keyboard.page.down", InputConstants.KEY_PAGEDOWN);
    }

    /** Whether the key for a mapping name (such as {@code "key.keyboard.left.shift"}) is currently held down. */
    public static boolean isDown(String name) {
        return KeyState.down(name);
    }

    /** Converts this version's key code to its GLFW equivalent (identity on 1.19.2-1.19.4). */
    public static int toLegacyGlfw(int key) {
        return key;
    }

    /** Converts a GLFW key code to this version's key code (identity on 1.19.2-1.19.4). */
    public static int fromLegacyGlfw(int glfwKey) {
        return glfwKey;
    }
}
