package com.itmecasey.barelycore.api.client;

import com.itmecasey.barelycore.internal.KeyState;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Version-safe keyboard key checks and GLFW/SDL translation.
 * Minecraft 26.3 switched input from GLFW key codes to SDL scancodes (for example Escape changed from 256 to 41,
 * Enter from 257 to 40, A from 65 to 4). Key codes are resolved at runtime so combined jars built against one
 * version work on every version.
 */
public final class KeyCodes {
    private static final Map<Integer, Integer> GLFW_TO_SDL = new HashMap<>();
    private static final Map<Integer, Integer> SDL_TO_GLFW = new HashMap<>();
    private static Boolean sdl;

    static {
        for (int i = 0; i < 26; i++) {
            map(65 + i, 4 + i); // A-Z
        }
        for (int i = 1; i <= 9; i++) {
            map(48 + i, 29 + i); // 1-9
        }
        map(48, 39); // 0
        map(257, 40); // enter
        map(256, 41); // escape
        map(259, 42); // backspace
        map(258, 43); // tab
        map(32, 44); // space
        map(45, 45); // minus
        map(61, 46); // equal
        map(91, 47); // [
        map(93, 48); // ]
        map(92, 49); // backslash
        map(59, 51); // ;
        map(39, 52); // '
        map(96, 53); // grave accent
        map(44, 54); // ,
        map(46, 55); // .
        map(47, 56); // /
        map(280, 57); // caps lock
        for (int i = 0; i < 12; i++) {
            map(290 + i, 58 + i); // F1-F12
        }
        map(283, 70); // print screen
        map(281, 71); // scroll lock
        map(284, 72); // pause
        map(260, 73); // insert
        map(268, 74); // home
        map(266, 75); // page up
        map(261, 76); // delete
        map(269, 77); // end
        map(267, 78); // page down
        map(262, 79); // right
        map(263, 80); // left
        map(264, 81); // down
        map(265, 82); // up
        map(282, 83); // num lock
        map(331, 84); // keypad /
        map(332, 85); // keypad *
        map(333, 86); // keypad -
        map(334, 87); // keypad +
        map(335, 88); // keypad enter
        for (int i = 1; i <= 9; i++) {
            map(320 + i, 88 + i); // keypad 1-9
        }
        map(320, 98); // keypad 0
        map(330, 99); // keypad .
        map(348, 101); // menu
        map(341, 224); // left control
        map(340, 225); // left shift
        map(342, 226); // left alt
        map(343, 227); // left super
        map(345, 228); // right control
        map(344, 229); // right shift
        map(346, 230); // right alt
        map(347, 231); // right super
    }

    private KeyCodes() {
    }

    private static void map(int glfw, int scancode) {
        GLFW_TO_SDL.put(glfw, scancode);
        SDL_TO_GLFW.put(scancode, glfw);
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
        if (sdl == null) {
            sdl = resolve("key.keyboard.escape", InputConstants.KEY_ESCAPE) == 41;
        }
        return sdl;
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

    /** Converts this version's key code to its GLFW equivalent (no-op on 1.19.2-26.2; SDL to GLFW on 26.3+). */
    public static int toLegacyGlfw(int key) {
        return isSdl() ? SDL_TO_GLFW.getOrDefault(key, key) : key;
    }

    /** Converts a GLFW key code to this version's key code (no-op on 1.19.2-26.2; GLFW to SDL on 26.3+). */
    public static int fromLegacyGlfw(int glfwKey) {
        return isSdl() ? GLFW_TO_SDL.getOrDefault(glfwKey, -1) : glfwKey;
    }
}
