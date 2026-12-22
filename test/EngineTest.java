// Kyto Mouse Pro tests - run with test/run.sh (needs only a JDK).
import org.kyto.mouse.core.*;

import java.util.ArrayList;
import java.util.List;

public class EngineTest {
    static int fails = 0, checks = 0;

    static void check(boolean ok, String what) {
        checks++;
        if (!ok) {
            fails++;
            System.out.println("FAIL: " + what);
        }
    }

    static void eq(Object a, Object b, String what) {
        check(a == null ? b == null : a.equals(b), what + "  (got " + a + ", wanted " + b + ")");
    }

    static final class Rec implements Touch.Sink {
        final List<String> ev = new ArrayList<String>();

        public void send(int action, int idx, int count, int[] ids, float[] xs, float[] ys, long downTime, long now) {
            StringBuilder b = new StringBuilder();
            b.append(new String[]{"DOWN", "UP", "MOVE", "?3", "?4", "PDOWN", "PUP"}[action]);
            if (action == 5 || action == 6) b.append(idx);
            b.append('[');
            for (int k = 0; k < count; k++) {
                if (k > 0) b.append(' ');
                b.append(ids[k]).append('@').append(Math.round(xs[k])).append(',').append(Math.round(ys[k]));
            }
            ev.add(b.append(']').toString());
        }

        String take() {
            String s = ev.toString();
            ev.clear();
            return s;
        }
    }

    static final class Host implements Engine.Host {
        int mode = -1, learned = -1;
        boolean grab, curVisible;
        float cx, cy;
        int cursorCalls;
        final List<String> logs = new ArrayList<String>();
        final List<String> keys = new ArrayList<String>();

        public void sendKey(int k, boolean down) { keys.add(k + (down ? "v" : "^")); }
        public void cursor(float x, float y, boolean v) { cx = x; cy = y; curVisible = v; cursorCalls++; }
        public void mode(int m) { mode = m; }
        public void learned(int c) { learned = c; }
        public void grab(boolean on) { grab = on; }
        public void log(String s) { logs.add(s); }
    }

    static final class Clk implements Clock {
        long t = 1000;
        public long now() { return t; }
    }

    static Rec rec;
    static Host host;
    static Clk clk;
    static Engine eng;

    static boolean lobbyOn;      // the tests of the lobby switch it on; every other test starts straight in the match

    static void setup(Profile p) {
        if (!lobbyOn) p.settings.autoLobby = false;
        rec = new Rec();
        host = new Host();
        clk = new Clk();
        eng = new Engine(new Touch(rec, clk), host, clk);
        eng.setScreen(2000, 1000);
        eng.setProfile(p);
        eng.setActive(true);
        rec.take();
    }

    static void ticks(int ms) {
        for (int k = 0; k < ms; k += 8) {
            clk.t += 8;
            eng.tick();
        }
    }

    static int K(String n) { return KeyCodes.code(n); }

    public static void main(String[] a) {
        // ---------- stick
        setup(Profile.defaultProfile());
        check(host.grab, "grab on after start");
        eq(host.mode, Engine.GAME, "mode GAME after start");
        eng.key(K("W"), 1);
        eq(rec.take(), "[DOWN[0@320,700], MOVE[0@320,590]]", "W down: finger at the stick, pushed up");
        eng.key(K("D"), 1);
        eq(rec.take(), "[MOVE[0@398,622]]", "W+D: diagonal, same length");
        eng.key(K("W"), 0);
        eq(rec.take(), "[MOVE[0@430,700]]", "W released: right");
        eng.key(K("D"), 0);
        eq(rec.take(), "[UP[0@430,700]]", "D released: finger up");

        // ---------- fire (hold) + look
        eng.key(KeyCodes.BTN_LEFT, 1);
        eq(rec.take(), "[DOWN[0@1760,700]]", "fire holds a finger on the fire button");
        eng.mouseMove(10, 5);
        ticks(8);
        eq(rec.take(), "[PDOWN1[0@1760,700 1@1440,450], MOVE[0@1760,700 1@1450,455]]", "look: second finger down in the middle of the look circle, then moved");
        eng.key(KeyCodes.BTN_LEFT, 0);
        eq(rec.take(), "[PUP0[0@1760,700 1@1450,455]]", "fire released: first finger up, look finger stays");
        ticks(200);
        eq(rec.take(), "[UP[1@1450,455]]", "mouse still: look finger lifted");

        // ---------- look leaves its circle
        eng.mouseMove(250, 0);
        ticks(8);
        eq(rec.take(), "[DOWN[0@1440,450], MOVE[0@1690,450], UP[0@1690,450], DOWN[0@1440,450]]", "look: leaves the circle -> lift and down in the middle");
        ticks(200);
        rec.take();

        // ---------- tap / toggle
        eng.key(K("SPACE"), 1);
        eq(rec.take(), "[DOWN[0@1860,500]]", "jump: tap down");
        eng.key(K("SPACE"), 0);
        eq(rec.take(), "[]", "jump: release does nothing");
        ticks(48);
        eq(rec.take(), "[UP[0@1860,500]]", "jump: tap lifted after 40 ms");
        eng.key(KeyCodes.BTN_RIGHT, 1);
        eng.key(KeyCodes.BTN_RIGHT, 0);
        eq(rec.take(), "[DOWN[0@1600,520]]", "aim: toggle on");
        eng.key(KeyCodes.BTN_RIGHT, 1);
        eng.key(KeyCodes.BTN_RIGHT, 0);
        eq(rec.take(), "[UP[0@1600,520]]", "aim: toggle off");

        // ---------- cursor mode
        eng.key(K("LEFTALT"), 1);
        eq(host.mode, Engine.CURSOR, "alt: cursor mode");
        check(host.curVisible, "cursor visible");
        eng.mouseMove(100, 50);
        ticks(24);
        eq(Math.round(host.cx) + "," + Math.round(host.cy), "1150,575", "cursor moved (speed 1.5) from the middle");
        eng.key(KeyCodes.BTN_LEFT, 1);
        eq(rec.take(), "[DOWN[0@1150,575]]", "left click in cursor mode = touch at the pointer (not the fire button)");
        eng.mouseMove(10, 0);
        eq(rec.take(), "[MOVE[0@1165,575]]", "dragging with the pointer");
        eng.key(KeyCodes.BTN_LEFT, 0);
        eq(rec.take(), "[UP[0@1165,575]]", "click released");
        eng.key(K("LEFTALT"), 0);
        eq(host.mode, Engine.GAME, "alt released: back to game");
        check(!host.curVisible, "cursor hidden");

        // ---------- pause
        eng.key(K("W"), 1);
        rec.take();
        eng.key(K("GRAVE"), 1);
        eq(host.mode, Engine.PAUSED, "paused");
        check(!host.grab, "paused: devices given back to Android");
        eq(rec.take(), "[UP[0@320,590]]", "pause releases the fingers");
        eng.key(K("W"), 0);
        eng.key(K("W"), 1);
        eq(rec.take(), "[]", "paused: keys do nothing");
        eng.key(K("GRAVE"), 1);
        check(host.grab, "resumed: grabbed again");
        eq(host.mode, Engine.GAME, "resumed");
        eng.key(K("GRAVE"), 0);

        // ---------- wheel
        Profile p = Profile.defaultProfile();
        Profile.Item w = new Profile.Item();
        w.type = "tap"; w.key = "WHEEL_UP"; w.mode = "hold"; w.x = 0.5; w.y = 0.1;
        p.items.add(w);
        setup(p);
        eng.wheel(1);
        eq(rec.take(), "[DOWN[0@1000,100]]", "wheel up: tap down");
        ticks(48);
        eq(rec.take(), "[UP[0@1000,100]]", "wheel up: lifted after a moment");
        eng.wheel(-1);
        eq(rec.take(), "[]", "wheel down: nothing mapped");

        // ---------- macros
        p = Profile.defaultProfile();
        Profile.Item m = new Profile.Item();
        m.type = "macro"; m.key = "Z"; m.trigger = "press"; m.script = "tap 0.5 0.5 50\nwait 30\ntap 0.6 0.6 50  # second\nbogus 1 2";
        p.items.add(m);
        setup(p);
        eq(host.logs.size(), 1, "macro: the bad line is reported");
        eng.key(K("Z"), 1);
        eng.key(K("Z"), 0);
        ticks(8);
        eq(rec.take(), "[DOWN[0@1000,500]]", "macro: first tap");
        ticks(56);
        eq(rec.take(), "[UP[0@1000,500]]", "macro: first tap lifted");
        ticks(150);
        eq(rec.take(), "[DOWN[0@1200,600], UP[0@1200,600]]", "macro: second tap after the wait, then done");
        ticks(100);
        eq(rec.take(), "[]", "macro: ran once");

        p = Profile.defaultProfile();
        m = new Profile.Item();
        m.type = "macro"; m.key = "X"; m.trigger = "hold"; m.script = "tap 0.3 0.3 20";
        p.items.add(m);
        setup(p);
        eng.key(K("X"), 1);
        ticks(200);
        String got = rec.take();
        check(got.split("DOWN").length >= 4, "macro hold: repeats while held: " + got);
        eng.key(K("X"), 0);
        ticks(8);
        String after = rec.take();
        check(!after.contains("DOWN"), "macro hold: stops on release " + after);
        ticks(100);
        eq(rec.take(), "[]", "macro hold: really stopped");

        p = Profile.defaultProfile();
        m = new Profile.Item();
        m.type = "macro"; m.key = "C"; m.trigger = "toggle"; m.script = "down 0.4 0.4\nwait 20\nup 0.4 0.4";
        p.items.add(m);
        setup(p);
        eng.key(K("C"), 1);
        eng.key(K("C"), 0);
        ticks(100);
        check(rec.take().contains("DOWN"), "macro toggle: runs");
        eng.key(K("C"), 1);
        eng.key(K("C"), 0);
        rec.take();
        ticks(100);
        eq(rec.take(), "[]", "macro toggle: second press stops it");

        p = Profile.defaultProfile();
        m = new Profile.Item();
        m.type = "macro"; m.key = "V"; m.trigger = "press"; m.script = "swipe 0.2 0.5 0.4 0.5 80";
        p.items.add(m);
        setup(p);
        eng.key(K("V"), 1);
        ticks(8);
        ticks(8);
        ticks(100);
        String sw = rec.take();
        check(sw.startsWith("[DOWN[0@400,500]") && sw.contains("MOVE[0@") && sw.endsWith("UP[0@800,500]]"), "macro swipe: " + sw);

        // ---------- learn
        setup(Profile.defaultProfile());
        eng.learn(true);
        eng.key(K("Q"), 1);
        eq(host.learned, K("Q"), "learn: key reported");
        eq(rec.take(), "[]", "learn: key not used");
        eng.setActive(false);
        eq(host.mode, Engine.OFF, "off");
        check(!host.grab, "off: not grabbed");
        eng.learn(true);
        eng.wheel(1);
        eq(host.learned, KeyCodes.WHEEL_UP, "learn works while mapping is off, wheel too");

        // ---------- stop releases fingers
        setup(Profile.defaultProfile());
        eng.key(K("W"), 1);
        eng.key(KeyCodes.BTN_LEFT, 1);
        rec.take();
        eng.setActive(false);
        String stop = rec.take();
        check(stop.contains("PUP") && stop.contains("UP["), "stop: all fingers up " + stop);

        // ---------- rotation: positions follow the screen
        setup(Profile.defaultProfile());
        eng.setScreen(1000, 2000);
        eng.key(K("R"), 1);
        eq(rec.take(), "[DOWN[0@700,1680]]", "portrait: positions follow the new size");

        // ---------- Touch slots and order
        rec = new Rec(); clk = new Clk();
        Touch t = new Touch(rec, clk);
        int s0 = t.down(1, 1), s1 = t.down(2, 2), s2 = t.down(3, 3);
        t.up(s0);
        int s3 = t.down(4, 4);
        eq(s3, 0, "Touch: lowest free slot is reused");
        t.up(s1);
        eq(rec.take(), "[DOWN[0@1,1], PDOWN1[0@1,1 1@2,2], PDOWN2[0@1,1 1@2,2 2@3,3], PUP0[0@1,1 1@2,2 2@3,3], PDOWN0[0@4,4 1@2,2 2@3,3], PUP1[0@4,4 1@2,2 2@3,3]]", "Touch: event order");
        t.releaseAll();
        eq(t.fingers(), 0, "Touch: all up");
        for (int k = 0; k < 12; k++) t.down(k, k);
        eq(t.fingers(), 10, "Touch: ten fingers at most");

        // ---------- JSON / profile
        Profile d = Profile.defaultProfile();
        d.name = "Test \"q\"";
        String js = d.toJson();
        Profile d2 = Profile.fromJson(js);
        eq(d2.toJson(), js, "profile: JSON round trip");
        eq(d2.name, "Test \"q\"", "profile: name with quotes");
        eq(Profile.fromJson(d.toPrettyJson()).toJson(), js, "profile: pretty JSON round trip");
        eq(Profile.fromJson("{}").items.size(), 0, "profile: empty object ok");
        boolean threw = false;
        try { Profile.fromJson("{oops"); } catch (RuntimeException e) { threw = true; }
        check(threw, "profile: bad JSON is an error");
        eq(Json.write(Json.parse("{\"a\":[1,2.5,true,null,\"\\u0041\"]}")), "{\"a\":[1,2.5,true,null,\"A\"]}", "json basics");

        // ---------- devices
        String proc = "I: Bus=0019 Vendor=0000 Product=0003 Version=0000\nN: Name=\"gpio-keys\"\nP: Phys=gpio-keys/input0\nH: Handlers=kbd event0\nB: PROP=0\nB: EV=3\nB: KEY=10000000000000 0\n\n"
                + "I: Bus=0003 Vendor=046d Product=c077 Version=0111\nN: Name=\"Logitech USB Optical Mouse\"\nP: Phys=usb-xhci-hcd.0.auto-1/input0\nH: Handlers=mouse2 event4\nB: PROP=0\nB: EV=17\nB: KEY=1f0000 0 0 0 0\nB: REL=903\nB: MSC=10\n\n"
                + "I: Bus=0003 Vendor=04d9 Product=0169 Version=0110\nN: Name=\"USB Keyboard\"\nH: Handlers=sysrq kbd leds event5\nB: EV=120013\nB: KEY=1000000000007 ff9f207ac14057ff febeffdfffefffff fffffffffffffffe\nB: LED=7\n\n"
                + "I: Bus=0003 Vendor=04d9 Product=0169 Version=0110\nN: Name=\"USB Keyboard Consumer Control\"\nH: Handlers=kbd event6\nB: EV=13\nB: KEY=3000000000000 0\n";
        List<DeviceList.Dev> devs = DeviceList.parse(proc);
        eq(devs.size(), 4, "devices: four blocks");
        check(!devs.get(0).wanted(), "devices: built-in gpio keys ignored");
        check(devs.get(1).wanted() && devs.get(1).mouse && "event4".equals(devs.get(1).event), "devices: USB mouse found");
        check(devs.get(2).wanted() && devs.get(2).letters && devs.get(2).keys, "devices: USB keyboard with letters");
        check(devs.get(3).wanted() && !devs.get(3).letters, "devices: consumer control is read, not a keyboard");
        eq(devs.get(1).path(), "/dev/input/event4", "devices: path");
        List<DeviceList.Dev> odd = DeviceList.parse("I: Bus=0006 Vendor=1 Product=2 Version=3\nN: Name=\"Odd Hub Mouse\"\nH: Handlers=mouse3 event9\nB: EV=17\nB: KEY=1f0000 0 0 0 0\n\n"
                + "I: Bus=0019 Vendor=1 Product=2 Version=3\nN: Name=\"Phone keys\"\nH: Handlers=kbd event1\nB: KEY=1000000000007 ff9f207ac14057ff febeffdfffefffff fffffffffffffffe\n\n"
                + "I: Bus=0006 Vendor=1 Product=2 Version=3\nN: Name=\"uinput fingerprint\"\nH: Handlers=kbd event2\nB: KEY=3000000000000 0\n");
        check(odd.get(0).wanted(), "devices: a mouse on an unusual connection is still found");
        check(!odd.get(1).wanted(), "devices: the phone's own keys (even with letters) are left alone");
        check(!odd.get(2).wanted(), "devices: a virtual device without letters is left alone");

        // the Gamespace commands: only the known forms become a shell line
        check(GameCmd.argv("kyto:kill-all", 1)[2].equals("am kill-all"), "gamecmd: kill-all");
        check(GameCmd.argv("kyto:dnd:on", 1)[2].contains("set_dnd priority"), "gamecmd: do not disturb on");
        check(GameCmd.argv("kyto:bright:200", 1)[2].endsWith("screen_brightness 200"), "gamecmd: brightness");
        check(GameCmd.argv("kyto:bright:256", 1) == null && GameCmd.argv("kyto:bright:1;reboot", 1) == null, "gamecmd: strange brightness refused");
        check(GameCmd.argv("kyto:gamemode:performance:com.x.game", 1)[2].equals("cmd game mode performance com.x.game"), "gamecmd: game mode");
        check(GameCmd.argv("kyto:gamemode:performance:com.x;reboot", 1) == null, "gamecmd: strange package refused");
        check(GameCmd.argv("kyto:snap", 42)[2].contains("snap_42.png") && GameCmd.argv("kyto:rec:stop", 1)[2].equals("killall -2 screenrecord"), "gamecmd: snap, rec");
        check(GameCmd.argv("kyto:touches:on", 1)[2].equals("settings put system show_touches 1") && GameCmd.argv("kyto:touches:off", 1)[2].endsWith("show_touches 0"), "gamecmd: show touches on / off");
        check(GameCmd.argv("kyto:touches:2", 1) == null && GameCmd.argv("kyto:touches", 1) == null && GameCmd.argv("kyto:touches:on:1", 1) == null, "gamecmd: strange show touches refused");
        check(GameCmd.argv("reboot", 1) == null && GameCmd.argv("kyto:rm -rf /", 1) == null && GameCmd.argv("kyto:dnd:maybe", 1) == null, "gamecmd: anything else refused");

        // Android kernels list only "eventN" as handler (no "mouse2", no "kbd"): the mouse is known by its X / Y axes, the keyboard by its letters
        List<DeviceList.Dev> an = DeviceList.parse("I: Bus=0003 Vendor=1 Product=2 Version=0111\nN: Name=\"Instant USB Optical Mouse\"\nP: Phys=usb-1/input0\nH: Handlers=event5 \nB: PROP=0\nB: EV=17\nB: KEY=1f0000 0 0 0 0\nB: REL=903\nB: MSC=10\n\n"
                + "I: Bus=0003 Vendor=3 Product=4 Version=0110\nN: Name=\"SEMICO USB Keyboard\"\nH: Handlers=event6 \nB: EV=120013\nB: KEY=1000000000007 ff9f207ac14057ff febeffdfffefffff fffffffffffffffe\nB: LED=7\n\n"
                + "I: Bus=0003 Vendor=3 Product=4 Version=0110\nN: Name=\"SEMICO USB Keyboard System Control\"\nH: Handlers=event7 \nB: EV=13\nB: KEY=c000 100000 0 0 0\n\n"
                + "I: Bus=0000 Vendor=0 Product=0 Version=0\nN: Name=\"sec_touchscreen\"\nH: Handlers=event2 \nB: EV=b\nB: KEY=400 0 0 0 0\nB: ABS=6618000 0\n");
        eq(an.size(), 4, "devices (android style): four blocks");
        check(an.get(0).wanted() && an.get(0).mouse && !an.get(0).letters, "devices (android style): the mouse is found by its X / Y axes");
        check(an.get(1).wanted() && an.get(1).letters && !an.get(1).mouse, "devices (android style): the keyboard is found by its letters");
        check(!an.get(2).letters && !an.get(2).mouse, "devices (android style): the keyboard's media keys are not a keyboard");
        check(!an.get(3).wanted(), "devices (android style): the touch screen is left alone");
        List<DeviceList.Dev> nm = DeviceList.parse("I: Bus=0003 Vendor=1 Product=2 Version=3\nN: Name=\"Gaming Mouse\"\nH: Handlers=event8\n\nI: Bus=0003 Vendor=1 Product=2 Version=3\nN: Name=\"Mechanical Keyboard\"\nH: Handlers=event9\n");
        check(nm.get(0).wanted() && nm.get(0).mouse, "devices: no bitmaps at all - a device called Mouse is a mouse");
        check(nm.get(1).wanted() && nm.get(1).letters, "devices: no bitmaps at all - a device called Keyboard is a keyboard");

        // the helper may not read /proc/bus/input/devices (EACCES): `getevent -p` tells the same
        String ge = "add device 1: /dev/input/event7\n  bus:      0000\n  vendor    0000\n  product   0000\n  version   0000\n  name:     \"sec_touchscreen\"\n  location: \"\"\n  id:       \"\"\n  version:  1.0.1\n  events:\n    KEY (0001): 0145  014a\n    ABS (0003): 0000  : value 0, min 0, max 1079, fuzz 0, flat 0, resolution 0\n                0001  : value 0, min 0, max 2399, fuzz 0, flat 0, resolution 0\n  input props:\n    INPUT_PROP_DIRECT\n"
                + "add device 2: /dev/input/event5\n  bus:      0003\n  vendor    093a\n  product   2510\n  version   0111\n  name:     \"Instant USB Optical Mouse\"\n  location: \"usb-xhci-hcd.0.auto-1/input0\"\n  events:\n    KEY (0001): 0110  0111  0112  0113  0114  0115  0116  0117\n                0118\n    REL (0002): 0000  0001  0008\n    MSC (0004): 0004\n  input props:\n    <none>\n"
                + "add device 3: /dev/input/event6\n  bus:      0003\n  name:     \"SEMICO USB Keyboard\"\n  location: \"usb-xhci-hcd.0.auto-1/input1\"\n  events:\n    KEY (0001): 0001  0002  0003  0004  0005  0006  0007  0008  0009  000a  000b  000c  000d  000e  000f  0010\n                0011  0012  0013  0014  0015  0016  0017  0018  0019  001a  001b  001c  001d  001e  001f  0020\n    MSC (0004): 0004\n    LED (0011): 0000  0001  0002\n"
                + "add device 4: /dev/input/event8\n  bus:      0003\n  name:     \"SEMICO USB Keyboard System Control\"\n  events:\n    KEY (0001): 0074  0082  0116\n";
        List<DeviceList.Dev> gd = DeviceList.parseGetevent(ge);
        eq(gd.size(), 4, "getevent: four devices");
        check(!gd.get(0).wanted() && "event7".equals(gd.get(0).event), "getevent: the touch screen is left alone");
        check(gd.get(1).wanted() && gd.get(1).mouse && !gd.get(1).letters && "event5".equals(gd.get(1).event), "getevent: the mouse is found by its X / Y axes");
        eq(gd.get(1).name, "Instant USB Optical Mouse", "getevent: the name");
        check(gd.get(2).wanted() && gd.get(2).letters && !gd.get(2).mouse, "getevent: the keyboard is found by its letters (list over two lines)");
        check(!gd.get(3).letters && !gd.get(3).mouse, "getevent: the keyboard's system control is not a keyboard");
        List<DeviceList.Dev> go = DeviceList.parseGetevent("add device 1: /dev/input/event3\n  name:     \"Some Mouse\"\n  location: \"usb-xhci/input0\"\n  events:\n    REL (0002): 0000  0001\nadd device 2: /dev/input/event4\n  name:     \"fts_ts\"\n  events:\n    KEY (0001): 0145\n");
        check(go.get(0).wanted() && go.get(0).bus == 3, "getevent: no bus line - taken from the location (usb)");
        check(!go.get(1).wanted(), "getevent: unknown connection, but no mouse and no letters - left alone");
        eq(DeviceList.parseGetevent(null).size(), 0, "getevent: null is fine");
        eq(DeviceList.parseGetevent("").size(), 0, "getevent: empty is fine");
        eq(DeviceList.parseGetevent("could not get driver version for /dev/input/mice, Not a typewriter\n").size(), 0, "getevent: noise is fine");
        // asking the device itself: "bus|rel|key|name"
        DeviceList.Dev pm = DeviceList.fromProbe("event5", "3|103|1f0000|Instant USB Optical Mouse");
        check(pm != null && pm.wanted() && pm.mouse && !pm.letters, "probe: a mouse");
        DeviceList.Dev pk = DeviceList.fromProbe("event6", "3|0|7fffffffffffffff|SEMICO USB Keyboard");
        check(pk != null && pk.wanted() && pk.letters && !pk.mouse, "probe: a keyboard");
        DeviceList.Dev pt = DeviceList.fromProbe("event7", "0|0|20000000000|sec_touchscreen");
        check(pt != null && !pt.wanted(), "probe: the touch screen is left alone");
        check(DeviceList.fromProbe("event1", "!13") == null, "probe: an error answer is not a device");
        check(DeviceList.fromProbe("mice", "3|3|0|x") == null, "probe: only eventN");

        // ---------- evdev bytes (64-bit and 32-bit), split in pieces
        for (int bits = 0; bits < 2; bits++) {
            boolean is64 = bits == 0;
            EvdevParser ep = new EvdevParser(is64);
            final List<String> got2 = new ArrayList<String>();
            EvdevParser.Out out = new EvdevParser.Out() {
                public void key(int c, int v) { got2.add("K" + c + "=" + v); }
                public void rel(int c, int v) { got2.add("R" + c + "=" + v); }
                public void syn() { got2.add("S"); }
            };
            int sz = ep.eventSize(), off = is64 ? 16 : 8;
            byte[] buf = new byte[sz * 4];
            put(buf, 0 * sz + off, 1, 30, 1);       // key A down
            put(buf, 1 * sz + off, 2, 0, -3);       // REL_X -3
            put(buf, 2 * sz + off, 2, 8, 1);        // wheel
            put(buf, 3 * sz + off, 0, 0, 0);        // syn
            ep.feed(buf, 7, out);
            ep.feed(java.util.Arrays.copyOfRange(buf, 7, 50), 43, out);
            ep.feed(java.util.Arrays.copyOfRange(buf, 50, buf.length), buf.length - 50, out);
            eq(got2.toString(), "[K30=1, R0=-3, R8=1, S]", "evdev " + (is64 ? "64" : "32") + "-bit events");
        }

        // ---------- the router
        setup(Profile.defaultProfile());
        InputRouter rt = new InputRouter(eng);
        rt.key(K("W"), 1);
        rt.key(K("W"), 2);
        eq(rec.take(), "[DOWN[0@320,700], MOVE[0@320,590]]", "router: auto-repeat ignored");
        rt.rel(0, 4); rt.rel(1, -2); rt.rel(0, 1);
        rt.syn();
        ticks(8);
        check(rec.take().contains("1@1445,448"), "router: one move per frame, summed");

        // ---------- macros parser
        Macro mm = Macro.parse("tap 2 -1\nswipe 0 0 1 1\nwait 99999999\ndown 0.5\nfoo", 40);
        eq(mm.steps.size(), 3, "macro parser: 3 good lines");
        eq(mm.errors.size(), 2, "macro parser: 2 bad lines");
        eq(mm.steps.get(0).x1, 1.0, "macro parser: x clamped");
        eq(mm.steps.get(0).ms, 40, "macro parser: default tap ms");
        eq(mm.steps.get(2).ms, 60000, "macro parser: wait clamped");

        ControlsTest.run();
        LobbyTest.run();

        System.out.println(checks + " checks, " + fails + " failed");
        System.exit(fails == 0 ? 0 : 1);
    }

    static void put(byte[] b, int o, int type, int code, int value) {
        b[o] = (byte) type; b[o + 1] = (byte) (type >> 8);
        b[o + 2] = (byte) code; b[o + 3] = (byte) (code >> 8);
        b[o + 4] = (byte) value; b[o + 5] = (byte) (value >> 8); b[o + 6] = (byte) (value >> 16); b[o + 7] = (byte) (value >> 24);
    }
}
