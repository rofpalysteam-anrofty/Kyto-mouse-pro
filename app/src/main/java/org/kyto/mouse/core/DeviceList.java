// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse.core;

import java.util.ArrayList;
import java.util.List;

/** Reads /proc/bus/input/devices: which keyboards and mice (USB / Bluetooth) are plugged in, and which /dev/input/eventN belongs to each. */
public final class DeviceList {
    public static final class Dev {
        public String name = "";
        public int bus;
        public String event;            // "event4"
        public boolean mouse;           // moves like a mouse: a mouse handler, or relative X and Y axes (Android kernels often list neither handler)
        public boolean keys;            // has a keyboard handler
        public boolean letters;         // really a keyboard (has the A key)
        boolean sawBits;                // the /proc text said which keys / axes the device has

        public String path() {
            return "/dev/input/" + event;
        }

        public String id() {
            return event + ":" + name;
        }

        /**
         * USB (0003) or Bluetooth (0005) mouse / keyboard. Other kinds of connection are accepted too when the device is really a mouse or a
         * keyboard with letters (some OTG hubs and adapters show up differently); the phone's own buttons (bus 0019, 0018), the touch screen
         * and the fingerprint sensor are always left alone.
         */
        public boolean wanted() {
            if (event == null) return false;
            if (bus == 3 || bus == 5) return mouse || keys || letters;
            if (bus == 0x19 || bus == 0x18 || bus == 0) return false;
            return mouse || letters;
        }

        /** One line for the diagnostics: name, connection, handlers. */
        public String describe() {
            return name + " [" + event + ", bus " + Integer.toHexString(bus) + (mouse ? ", mouse" : "") + (keys ? ", kbd" : "") + (letters ? ", letters" : "") + "]";
        }

        public String kind() {
            return mouse ? "mouse" : (letters ? "keyboard" : "keys");
        }
    }

    public static List<Dev> parse(String text) {
        List<Dev> out = new ArrayList<Dev>();
        if (text == null) return out;
        Dev d = null;
        for (String raw : text.split("\n")) {
            String line = raw.trim();
            if (line.isEmpty()) {
                if (d != null) out.add(finish(d));
                d = null;
                continue;
            }
            if (d == null) d = new Dev();
            if (line.startsWith("I:")) {
                int k = line.indexOf("Bus=");
                if (k >= 0) {
                    int e = line.indexOf(' ', k);
                    try {
                        d.bus = Integer.parseInt(line.substring(k + 4, e < 0 ? line.length() : e).trim(), 16);
                    } catch (NumberFormatException ignore) {
                    }
                }
            } else if (line.startsWith("N:")) {
                int a = line.indexOf('"'), b = line.lastIndexOf('"');
                d.name = a >= 0 && b > a ? line.substring(a + 1, b) : line.substring(2).trim();
            } else if (line.startsWith("H:")) {
                for (String t : line.substring(line.indexOf('=') + 1).trim().split("\\s+")) {
                    if (t.matches("event\\d+")) d.event = t;
                    else if (t.matches("mouse\\d+")) d.mouse = true;
                    else if (t.equals("kbd")) d.keys = true;
                }
            } else if (line.startsWith("B:") && line.contains("REL=")) {
                // Android kernels usually list only "eventN" as handler, so a mouse is recognised by its relative X and Y axes instead
                String[] words = line.substring(line.indexOf("REL=") + 4).trim().split("\\s+");
                try {
                    long low = Long.parseUnsignedLong(words[words.length - 1], 16);
                    d.sawBits = true;
                    if ((low & 3) == 3) d.mouse = true;
                } catch (NumberFormatException ignore) {
                }
            } else if (line.startsWith("B:") && line.contains("KEY=")) {
                String[] words = line.substring(line.indexOf("KEY=") + 4).trim().split("\\s+");
                try {
                    long low = Long.parseUnsignedLong(words[words.length - 1], 16);   // bits 0..31 (or 0..63) are always in the last word
                    d.sawBits = true;
                    d.letters = ((low >> 30) & 1) != 0 && ((low >> 16) & 1) != 0;     // KEY_A and KEY_Q
                } catch (NumberFormatException ignore) {
                }
            }
        }
        if (d != null) out.add(finish(d));
        return out;
    }

    /** A kernel that does not say which keys and axes a device has: go by its name. */
    private static Dev finish(Dev d) {
        if (!d.sawBits && d.event != null) {
            String n = d.name.toLowerCase(java.util.Locale.ROOT);
            if (n.contains("mouse")) d.mouse = true;
            else if (n.contains("keyboard") && !n.contains("consumer") && !n.contains("system control")) d.letters = true;
        }
        return d;
    }
}
