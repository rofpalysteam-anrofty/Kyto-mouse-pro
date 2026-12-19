// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse.core;

import java.util.ArrayList;
import java.util.List;

/**
 * A macro is a few lines of text (x and y are 0..1 of the screen, ms are milliseconds):
 *   tap X Y [ms]                 touch one place for a moment (default 40 ms)
 *   swipe X1 Y1 X2 Y2 [ms]       drag a finger from one place to another (default 200 ms)
 *   down X Y   /   up X Y        hold a finger on a place / let it go
 *   wait ms                      do nothing for a while
 * Lines may have  # comments.
 */
public final class Macro {
    public static final int WAIT = 0, TAP = 1, SWIPE = 2, DOWN = 3, UP = 4;

    public static final class Step {
        public int type;
        public double x1, y1, x2, y2;
        public int ms;
    }

    public final List<Step> steps = new ArrayList<Step>();
    public final List<String> errors = new ArrayList<String>();

    public static Macro parse(String script, int defaultTapMs) {
        Macro m = new Macro();
        String[] lines = (script == null ? "" : script).split("\n");
        for (int n = 0; n < lines.length; n++) {
            String line = lines[n];
            int hash = line.indexOf('#');
            if (hash >= 0) line = line.substring(0, hash);
            line = line.trim();
            if (line.isEmpty()) continue;
            String[] t = line.split("\\s+");
            String cmd = t[0].toLowerCase();
            try {
                Step s = new Step();
                if (cmd.equals("wait") && t.length >= 2) {
                    s.type = WAIT;
                    s.ms = ms(t[1], 0, 60000);
                } else if (cmd.equals("tap") && t.length >= 3) {
                    s.type = TAP;
                    s.x1 = pos(t[1]);
                    s.y1 = pos(t[2]);
                    s.ms = t.length >= 4 ? ms(t[3], 10, 10000) : defaultTapMs;
                } else if (cmd.equals("swipe") && t.length >= 5) {
                    s.type = SWIPE;
                    s.x1 = pos(t[1]);
                    s.y1 = pos(t[2]);
                    s.x2 = pos(t[3]);
                    s.y2 = pos(t[4]);
                    s.ms = t.length >= 6 ? ms(t[5], 10, 10000) : 200;
                } else if ((cmd.equals("down") || cmd.equals("up")) && t.length >= 3) {
                    s.type = cmd.equals("down") ? DOWN : UP;
                    s.x1 = pos(t[1]);
                    s.y1 = pos(t[2]);
                } else {
                    m.errors.add("line " + (n + 1) + ": " + line);
                    continue;
                }
                m.steps.add(s);
            } catch (NumberFormatException e) {
                m.errors.add("line " + (n + 1) + ": " + line);
            }
        }
        return m;
    }

    private static double pos(String s) {
        double v = Double.parseDouble(s);
        return v < 0 ? 0 : (v > 1 ? 1 : v);
    }

    private static int ms(String s, int lo, int hi) {
        int v = (int) Math.round(Double.parseDouble(s));
        return v < lo ? lo : (v > hi ? hi : v);
    }
}
