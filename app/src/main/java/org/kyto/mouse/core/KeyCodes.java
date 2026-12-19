// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Linux evdev key / button codes <-> the names used in profiles. The mouse wheel gets two codes of its own. */
public final class KeyCodes {
    public static final int MAX = 0x2100;
    public static final int BTN_LEFT = 272, BTN_RIGHT = 273, BTN_MIDDLE = 274, BTN_SIDE = 275, BTN_EXTRA = 276;
    public static final int WHEEL_UP = 0x2000, WHEEL_DOWN = 0x2001;

    private static final Map<String, Integer> BY_NAME = new HashMap<String, Integer>();
    private static final Map<Integer, String> BY_CODE = new HashMap<Integer, String>();
    private static final List<String> NAMES = new ArrayList<String>();

    private static void add(String name, int code) {
        BY_NAME.put(name, code);
        BY_CODE.put(code, name);
        NAMES.add(name);
    }

    static {
        add("ESC", 1);
        String digits = "1234567890";
        for (int k = 0; k < digits.length(); k++) add(String.valueOf(digits.charAt(k)), 2 + k);
        add("MINUS", 12); add("EQUAL", 13); add("BACKSPACE", 14); add("TAB", 15);
        String row1 = "QWERTYUIOP";
        for (int k = 0; k < row1.length(); k++) add(String.valueOf(row1.charAt(k)), 16 + k);
        add("LEFTBRACE", 26); add("RIGHTBRACE", 27); add("ENTER", 28); add("LEFTCTRL", 29);
        String row2 = "ASDFGHJKL";
        for (int k = 0; k < row2.length(); k++) add(String.valueOf(row2.charAt(k)), 30 + k);
        add("SEMICOLON", 39); add("APOSTROPHE", 40); add("GRAVE", 41); add("LEFTSHIFT", 42); add("BACKSLASH", 43);
        String row3 = "ZXCVBNM";
        for (int k = 0; k < row3.length(); k++) add(String.valueOf(row3.charAt(k)), 44 + k);
        add("COMMA", 51); add("DOT", 52); add("SLASH", 53); add("RIGHTSHIFT", 54); add("LEFTALT", 56);
        add("SPACE", 57); add("CAPSLOCK", 58);
        for (int k = 1; k <= 10; k++) add("F" + k, 58 + k);
        add("F11", 87); add("F12", 88);
        add("RIGHTCTRL", 97); add("RIGHTALT", 100); add("HOME", 102); add("UP", 103); add("PAGEUP", 104);
        add("LEFT", 105); add("RIGHT", 106); add("END", 107); add("DOWN", 108); add("PAGEDOWN", 109);
        add("INSERT", 110); add("DELETE", 111);
        add("MOUSE_LEFT", BTN_LEFT); add("MOUSE_RIGHT", BTN_RIGHT); add("MOUSE_MIDDLE", BTN_MIDDLE);
        add("MOUSE_SIDE", BTN_SIDE); add("MOUSE_EXTRA", BTN_EXTRA);
        add("WHEEL_UP", WHEEL_UP); add("WHEEL_DOWN", WHEEL_DOWN);
    }

    private KeyCodes() {
    }

    /** -1 when the name is unknown. */
    public static int code(String name) {
        if (name == null) return -1;
        Integer c = BY_NAME.get(name.trim().toUpperCase());
        return c == null ? -1 : c;
    }

    public static String name(int code) {
        String n = BY_CODE.get(code);
        return n != null ? n : "KEY_" + code;
    }

    public static String[] names() {
        return NAMES.toArray(new String[0]);
    }

    public static boolean known(int code) {
        return BY_CODE.containsKey(code);
    }
}
