// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse.core;

import java.util.HashMap;
import java.util.Map;

/** Linux key numbers (what the keyboard sends) to Android KeyEvent numbers, plus the named actions (music, home, back ...). */
public final class AndroidKeys {
    public static final int HOME = 3, BACK = 4, VOLUME_UP = 24, VOLUME_DOWN = 25, ENTER = 66, ESCAPE = 111, MEDIA_PLAY_PAUSE = 85, MEDIA_STOP = 86,
            MEDIA_NEXT = 87, MEDIA_PREVIOUS = 88, VOLUME_MUTE = 164, APP_SWITCH = 187;
    public static final int META_SHIFT = 0x1, META_ALT = 0x2, META_CTRL = 0x1000;

    /** What an "action" component can do. */
    public static final String[] ACTIONS = {"play_pause", "next", "prev", "vol_up", "vol_down", "mute", "stop_music", "home", "back", "recents"};

    private static final Map<Integer, Integer> MAP = new HashMap<Integer, Integer>();

    static {
        // digits: linux 2..10 = 1..9, 11 = 0 ; android 0 = 7 ... 9 = 16
        for (int k = 0; k < 9; k++) MAP.put(2 + k, 8 + k);
        MAP.put(11, 7);
        String r1 = "QWERTYUIOP", r2 = "ASDFGHJKL", r3 = "ZXCVBNM";
        for (int k = 0; k < r1.length(); k++) MAP.put(16 + k, 29 + (r1.charAt(k) - 'A'));
        for (int k = 0; k < r2.length(); k++) MAP.put(30 + k, 29 + (r2.charAt(k) - 'A'));
        for (int k = 0; k < r3.length(); k++) MAP.put(44 + k, 29 + (r3.charAt(k) - 'A'));
        MAP.put(1, ESCAPE);
        MAP.put(12, 69); MAP.put(13, 70); MAP.put(14, 67); MAP.put(15, 61);
        MAP.put(26, 71); MAP.put(27, 72); MAP.put(28, ENTER); MAP.put(29, 113);
        MAP.put(39, 74); MAP.put(40, 75); MAP.put(41, 68); MAP.put(42, 59); MAP.put(43, 73);
        MAP.put(51, 55); MAP.put(52, 56); MAP.put(53, 76); MAP.put(54, 60); MAP.put(56, 57);
        MAP.put(57, 62); MAP.put(58, 115);
        for (int k = 0; k < 10; k++) MAP.put(59 + k, 131 + k);      // F1..F10
        MAP.put(87, 141); MAP.put(88, 142);                          // F11, F12
        MAP.put(97, 114); MAP.put(100, 58);
        MAP.put(102, 122); MAP.put(103, 19); MAP.put(104, 92); MAP.put(105, 21); MAP.put(106, 22);
        MAP.put(107, 123); MAP.put(108, 20); MAP.put(109, 93); MAP.put(110, 124); MAP.put(111, 112);
    }

    private AndroidKeys() {
    }

    private static String[] reverse;

    /** The name (see KeyCodes) of the Linux key that has this Android key number; null when we do not know it. */
    public static synchronized String linuxName(int androidKey) {
        if (reverse == null) {
            reverse = new String[400];
            for (int c = 1; c < 0x100; c++) {
                int a = map(c);
                if (a > 0 && a < reverse.length && reverse[a] == null) reverse[a] = KeyCodes.name(c);
            }
        }
        return androidKey > 0 && androidKey < reverse.length ? reverse[androidKey] : null;
    }

    /** The Android key number for a Linux key number, or -1 (mouse buttons and unknown keys). */
    public static int map(int linux) {
        Integer a = MAP.get(linux);
        return a == null ? -1 : a;
    }

    /** The Android key number of a named action, or -1. */
    public static int action(String name) {
        if (name == null) return -1;
        switch (name) {
            case "play_pause": return MEDIA_PLAY_PAUSE;
            case "next": return MEDIA_NEXT;
            case "prev": return MEDIA_PREVIOUS;
            case "vol_up": return VOLUME_UP;
            case "vol_down": return VOLUME_DOWN;
            case "mute": return VOLUME_MUTE;
            case "stop_music": return MEDIA_STOP;
            case "home": return HOME;
            case "back": return BACK;
            case "recents": return APP_SWITCH;
            default: return -1;
        }
    }

    /** The meta state bit that a modifier key sets, or 0. */
    public static int meta(int android) {
        if (android == 59 || android == 60) return META_SHIFT;
        if (android == 57 || android == 58) return META_ALT;
        if (android == 113 || android == 114) return META_CTRL;
        return 0;
    }
}
