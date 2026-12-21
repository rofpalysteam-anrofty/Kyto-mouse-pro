// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse.core;

import java.util.ArrayList;
import java.util.List;

/**
 * Which keyboards and mice (USB / Bluetooth) are plugged in, and which /dev/input/eventN belongs to each. Three sources, because the helper
 * (shell user) is not allowed to read /proc/bus/input/devices on many phones (EACCES):
 * that file ({@link #parse}), the output of `getevent -p` ({@link #parseGetevent}), and asking each /dev/input/eventN directly ({@link #fromProbe}).
 */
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

    private static boolean isHex4(String t) {
        return t.matches("[0-9a-fA-F]{4}");
    }

    private static int hex(String t) {
        return Integer.parseInt(t, 16);
    }

    /**
     * Output of `getevent -p`:
     * <pre>
     * add device 1: /dev/input/event5
     *   bus:      0003
     *   name:     "Instant USB Optical Mouse"
     *   location: "usb-xhci-hcd.0.auto-1/input0"
     *   events:
     *     KEY (0001): 0110  0111  0112
     *     REL (0002): 0000  0001  0008
     * </pre>
     * Old versions leave out `bus:`; then the connection is guessed from `location:` (usb / bluetooth), else it stays unknown (-1).
     */
    public static List<Dev> parseGetevent(String text) {
        List<Dev> out = new ArrayList<Dev>();
        if (text == null) return out;
        Dev d = null;
        String location = "";
        boolean busSeen = false;
        int section = -1;                 // type code of the list being read: 1 = KEY, 2 = REL, others are skipped
        boolean hasX = false, hasY = false, hasA = false, hasQ = false;
        for (String raw : text.split("\r?\n")) {
            String line = raw.trim();
            if (line.isEmpty()) continue;
            if (line.startsWith("add device")) {
                if (d != null) out.add(endGetevent(d, location, busSeen, hasX && hasY, hasA && hasQ));
                d = null;
                int k = line.indexOf("/dev/input/");
                if (k >= 0) {
                    String path = line.substring(k).trim();
                    int sp = path.indexOf(' ');
                    if (sp > 0) path = path.substring(0, sp);
                    d = new Dev();
                    d.bus = -1;
                    d.event = path.substring(path.lastIndexOf('/') + 1);
                    location = "";
                    busSeen = false;
                    section = -1;
                    hasX = hasY = hasA = hasQ = false;
                }
                continue;
            }
            if (d == null) continue;
            if (line.startsWith("bus:") || line.startsWith("bus ")) {
                try {
                    d.bus = hex(line.substring(4).trim().split("\\s+")[0]);
                    busSeen = true;
                } catch (RuntimeException ignore) {
                }
            } else if (line.startsWith("name:")) {
                int a = line.indexOf('"'), b = line.lastIndexOf('"');
                d.name = a >= 0 && b > a ? line.substring(a + 1, b) : line.substring(5).trim();
            } else if (line.startsWith("location:")) {
                int a = line.indexOf('"'), b = line.lastIndexOf('"');
                location = a >= 0 && b > a ? line.substring(a + 1, b) : line.substring(9).trim();
            } else if (line.startsWith("events:")) {
                section = -1;
            } else if (line.startsWith("input props:")) {
                section = -1;
            } else if (line.matches("^[A-Z]+\\s*\\([0-9a-fA-F]+\\)\\s*:.*")) {
                // "KEY (0001): 0110 0111 ..." (ABS lines look like "ABS (0003): 0000 : value ..." and are skipped)
                int open = line.indexOf('('), close = line.indexOf(')');
                try {
                    section = hex(line.substring(open + 1, close).trim());
                } catch (RuntimeException e) {
                    section = -1;
                }
                String rest = line.substring(line.indexOf(':', close) + 1);
                for (String t : rest.trim().split("\\s+")) {
                    if (section == 1 || section == 2) {
                        if (!isHex4(t)) continue;
                        int c = hex(t);
                        if (section == 2) {
                            if (c == 0) hasX = true;
                            else if (c == 1) hasY = true;
                        } else {
                            if (c == 0x1e) hasA = true;
                            else if (c == 0x10) hasQ = true;
                        }
                    }
                }
                if (section == 1 || section == 2) d.sawBits = true;
            } else if (section == 1 || section == 2) {
                // long lists go on over several lines: only codes in them
                for (String t : line.split("\\s+")) {
                    if (!isHex4(t)) continue;
                    int c = hex(t);
                    if (section == 2) {
                        if (c == 0) hasX = true;
                        else if (c == 1) hasY = true;
                    } else {
                        if (c == 0x1e) hasA = true;
                        else if (c == 0x10) hasQ = true;
                    }
                }
            }
        }
        if (d != null) out.add(endGetevent(d, location, busSeen, hasX && hasY, hasA && hasQ));
        return out;
    }

    private static Dev endGetevent(Dev d, String location, boolean busSeen, boolean xy, boolean aq) {
        if (xy) d.mouse = true;
        if (aq) d.letters = true;
        if (!busSeen) {
            String l = location.toLowerCase(java.util.Locale.ROOT);
            if (l.contains("usb")) d.bus = 3;
            else if (l.contains("bluetooth") || l.contains("uhid") || l.contains("hid-")) d.bus = 5;
        }
        return finish(d);
    }

    /**
     * What the native probe (native/kytograb.c, info) tells about one /dev/input/eventN: "bus|rel|key|name" with the bus number, the first
     * 8 relative axes and the first 64 keys as hex numbers (bit n = code n). Returns null when the answer is not understood.
     */
    public static Dev fromProbe(String event, String info) {
        if (event == null || info == null || !event.matches("event\\d+")) return null;
        String[] p = info.split("\\|", 4);
        if (p.length < 4) return null;
        Dev d = new Dev();
        d.event = event;
        d.name = p[3].trim();
        try {
            d.bus = Integer.parseInt(p[0].trim(), 16);
            long rel = Long.parseUnsignedLong(p[1].trim(), 16);
            long key = Long.parseUnsignedLong(p[2].trim(), 16);
            d.mouse = (rel & 3) == 3;
            d.letters = ((key >> 30) & 1) != 0 && ((key >> 16) & 1) != 0;
            d.sawBits = true;
        } catch (NumberFormatException e) {
            return null;
        }
        return d;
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
