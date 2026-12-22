// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse.core;

import java.util.regex.Pattern;

/**
 * The commands that the Gamespace screens send to the privileged helper (through the "force stop" call, with a "kyto:" in front).
 * Only these exact forms are turned into a shell command line; everything else is refused, so a strange text can never reach the shell.
 */
public final class GameCmd {
    public static final String SNAP_DIR = "/sdcard/Pictures/KytoGamespace", REC_DIR = "/sdcard/Movies/KytoGamespace";
    private static final Pattern PKG = Pattern.compile("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z0-9_]+)+");

    private GameCmd() {
    }

    private static String[] sh(String line) {
        return new String[]{"sh", "-c", line};
    }

    private static String scan(String file) {
        return " && am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d file://" + file + " >/dev/null 2>&1";
    }

    /** The command line for the shell, or null when the text is not one of the known commands. now = the time, for file names. */
    public static String[] argv(String s, long now) {
        if (s == null || s.length() > 120 || !s.startsWith("kyto:")) return null;
        String[] p = s.substring(5).split(":", -1);
        String c = p[0];
        if (p.length == 1) {
            if (c.equals("kill-all")) return sh("am kill-all");
            if (c.equals("snap")) {
                String f = SNAP_DIR + "/snap_" + now + ".png";
                return sh("mkdir -p " + SNAP_DIR + " && screencap -p " + f + scan(f));
            }
            return null;
        }
        if (p.length == 2) {
            String v = p[1];
            boolean on = v.equals("on"), off = v.equals("off");
            if (c.equals("rec")) {
                if (v.equals("start")) {
                    String f = REC_DIR + "/rec_" + now + ".mp4";
                    return sh("mkdir -p " + REC_DIR + " && screenrecord --time-limit 180 " + f + scan(f));
                }
                if (v.equals("stop")) return sh("killall -2 screenrecord");
                return null;
            }
            if (c.equals("dnd") && (on || off)) return sh("cmd notification set_dnd " + (on ? "priority" : "off"));
            if (c.equals("headsup") && (on || off)) return sh("settings put global heads_up_notifications_enabled " + (on ? "1" : "0"));
            if (c.equals("touches") && (on || off)) return sh("settings put system show_touches " + (on ? "1" : "0"));
            if (c.equals("rot") && (on || off)) return sh("settings put system accelerometer_rotation " + (on ? "1" : "0"));
            if (c.equals("perf") && (on || off)) return sh("cmd power set-fixed-performance-mode-enabled " + (on ? "true" : "false"));
            if (c.equals("bright") && v.matches("[0-9]{1,3}")) {
                int n = Integer.parseInt(v);
                if (n < 0 || n > 255) return null;
                return sh("settings put system screen_brightness_mode 0; settings put system screen_brightness " + n);
            }
            return null;
        }
        if (p.length == 3 && c.equals("gamemode")) {
            String mode = p[1];
            if (!(mode.equals("standard") || mode.equals("performance") || mode.equals("battery"))) return null;
            if (p[2].length() > 100 || !PKG.matcher(p[2]).matches()) return null;
            return sh("cmd game mode " + mode + " " + p[2]);
        }
        return null;
    }
}
