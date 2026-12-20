// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** One layout ("profile"): what each key / mouse button does on the touch screen, plus the settings. Positions are 0..1 of the screen. */
public final class Profile {
    public String name = "Default";
    public Settings settings = new Settings();
    public List<Item> items = new ArrayList<Item>();

    public static final class Settings {
        public double sensX = 1.0, sensY = 1.0;        // pixels of finger movement per mouse count
        public int lookIdleMs = 150;                    // the "camera finger" is lifted when the mouse is still for this long
        public int tapMs = 40;                          // how long a "tap" touches the screen
        public String pauseKey = "GRAVE";               // pause / resume (the keyboard and mouse work normally while paused)
        public String cursorKey = "LEFTALT";            // show the pointer
        public String cursorMode = "hold";              // hold | toggle
        public double cursorSpeed = 1.5;
        public String cursorStyle = "arrow";            // arrow | dot | cross | ring
        public String cursorColor = "#FFFFFF";
        public int cursorSize = 22;                     // dp (with cursorAuto: 22 is the normal size, the screen decides the rest)
        public int cursorAlpha = 230;                   // 0..255
        public boolean hints = true;                    // draw the labels of the layout on the game
        public boolean grabMouse = true;                // take the mouse away from Android while mapping
        public boolean grabKeyboard = true;
        public int pollHz = 0;                          // highest mouse polling rate: 125 | 250 | 500 | 0 = no limit
        public String hintColor = "#FFFFFF";            // colour of the labels over the game
        public int hintAlpha = 150;                     // 0..255
        public String typeKey = "";                     // starts "type with the keyboard" ("" = only from the menu)
        public boolean showTouches = false;             // Android's "show touches" while mapping
        public boolean autoLobby = true;                // start in the lobby: a pointer, the mouse clicks. WASD (or the mode key) starts the match: the mouse turns the camera
        public String modeKey = "F2";                   // switches between lobby and match ("" = only from the menu)
        public boolean hintsInMatch = false;            // show the key labels during the match (default: they fade away, only the ball stays)
        public boolean autoLandscape = true;            // lock the screen to landscape while mapping, give it back after
        public boolean cursorAuto = true;               // the size of the pointer follows the size of the screen
    }

    public static final class Item {
        public String type = "tap";                     // tap | stick | look | macro | swipe | wheel | aim | freelook | turbo | act | recoil
        public String key = "";                         // tap, macro, swipe, aim, freelook, turbo, act, recoil
        public String mode = "hold";                    // tap: hold | tap | toggle; swipe: hold | tap; turbo: hold | toggle; wheel: "invert" turns it around
        public String up = "W", left = "A", down = "S", right = "D";   // stick
        public String trigger = "press";                // macro: press | hold | loop | toggle | release | both
        public String script = "";                      // macro
        public String stopKey = "";                     // macro: ends a running macro
        public String action = "play_pause";            // act: see AndroidKeys.ACTIONS
        public double x = 0.5, y = 0.5, r = 0.06;
        public double x2 = 0.6, y2 = 0.5;               // swipe: where it ends
        public int ms = 0;                              // swipe / wheel: time of the move, turbo: time between taps (0 = the default of the type)
        public double scale = 1.0;                      // aim, freelook: how fast the mouse moves the finger
        public double vx = 0, vy = 0;                   // recoil: pixels per second the camera is pulled

        public Item copy() {
            return fromMap(toMap());
        }

        /** The size a new item of this type starts with (a fraction of the short side of the screen). */
        public static double defaultRadius(String type) {
            switch (type) {
                case "tap":
                case "turbo":
                case "swipe":
                    return 0.045;
                case "look":
                case "freelook":
                    return 0.2;
                case "wheel":
                    return 0.08;
                default:
                    return 0.1;
            }
        }

        /** Items that sit at a place on the screen (macro, act and recoil only have a key). */
        public static boolean placed(String type) {
            return !(type.equals("macro") || type.equals("act") || type.equals("recoil"));
        }

        public Map<String, Object> toMap() {
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            m.put("type", type);
            switch (type) {
                case "tap":
                    m.put("key", key);
                    m.put("mode", mode);
                    break;
                case "turbo":
                    m.put("key", key);
                    m.put("mode", mode);
                    m.put("ms", ms);
                    break;
                case "swipe":
                    m.put("key", key);
                    m.put("mode", mode);
                    m.put("x2", x2);
                    m.put("y2", y2);
                    m.put("ms", ms);
                    break;
                case "wheel":
                    m.put("mode", mode);
                    m.put("ms", ms);
                    break;
                case "aim":
                case "freelook":
                    m.put("key", key);
                    m.put("scale", scale);
                    break;
                case "stick":
                    m.put("up", up);
                    m.put("left", left);
                    m.put("down", down);
                    m.put("right", right);
                    break;
                case "act":
                    m.put("key", key);
                    m.put("action", action);
                    break;
                case "recoil":
                    m.put("key", key);
                    m.put("vx", vx);
                    m.put("vy", vy);
                    break;
                case "macro":
                    m.put("key", key);
                    m.put("trigger", trigger);
                    m.put("script", script);
                    m.put("stopKey", stopKey);
                    break;
                default:
                    break;
            }
            if (placed(type)) {
                m.put("x", x);
                m.put("y", y);
                m.put("r", r);
            }
            return m;
        }

        public static Item fromMap(Map<String, Object> m) {
            Item it = new Item();
            it.type = Json.str(m, "type", "tap");
            it.key = Json.str(m, "key", "");
            it.mode = Json.str(m, "mode", "hold");
            it.up = Json.str(m, "up", "W");
            it.left = Json.str(m, "left", "A");
            it.down = Json.str(m, "down", "S");
            it.right = Json.str(m, "right", "D");
            it.trigger = Json.str(m, "trigger", "press");
            it.script = Json.str(m, "script", "");
            it.stopKey = Json.str(m, "stopKey", "");
            it.action = Json.str(m, "action", "play_pause");
            it.x = clamp(Json.num(m, "x", 0.5), 0, 1);
            it.y = clamp(Json.num(m, "y", 0.5), 0, 1);
            it.r = clamp(Json.num(m, "r", defaultRadius(it.type)), 0.01, 0.6);
            it.x2 = clamp(Json.num(m, "x2", 0.6), 0, 1);
            it.y2 = clamp(Json.num(m, "y2", 0.5), 0, 1);
            it.ms = (int) clamp(Json.num(m, "ms", 0), 0, 60000);
            it.scale = clamp(Json.num(m, "scale", 1.0), 0.05, 10);
            it.vx = clamp(Json.num(m, "vx", 0), -5000, 5000);
            it.vy = clamp(Json.num(m, "vy", 0), -5000, 5000);
            return it;
        }

        public String label() {
            switch (type) {
                case "stick": return up + left + down + right;
                case "look": return "LOOK";
                case "macro": return "M " + key;
                case "act": return key + " > " + action;
                case "recoil": return "RECOIL " + key;
                case "wheel": return "WHEEL";
                case "freelook": return "FREE " + key;
                case "aim": return "AIM " + key;
                case "swipe": return key + " >>";
                case "turbo": return "AUTO " + key;
                default: return key;
            }
        }
    }

    static double clamp(double v, double lo, double hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    public Item firstOf(String type) {
        for (Item it : items) if (it.type.equals(type)) return it;
        return null;
    }

    public Map<String, Object> toMap() {
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        m.put("name", name);
        Map<String, Object> s = new LinkedHashMap<String, Object>();
        s.put("sensX", settings.sensX);
        s.put("sensY", settings.sensY);
        s.put("lookIdleMs", settings.lookIdleMs);
        s.put("tapMs", settings.tapMs);
        s.put("pauseKey", settings.pauseKey);
        s.put("cursorKey", settings.cursorKey);
        s.put("cursorMode", settings.cursorMode);
        s.put("cursorSpeed", settings.cursorSpeed);
        s.put("cursorStyle", settings.cursorStyle);
        s.put("cursorColor", settings.cursorColor);
        s.put("cursorSize", settings.cursorSize);
        s.put("cursorAlpha", settings.cursorAlpha);
        s.put("hints", settings.hints);
        s.put("grabMouse", settings.grabMouse);
        s.put("grabKeyboard", settings.grabKeyboard);
        s.put("pollHz", settings.pollHz);
        s.put("hintColor", settings.hintColor);
        s.put("hintAlpha", settings.hintAlpha);
        s.put("typeKey", settings.typeKey);
        s.put("showTouches", settings.showTouches);
        s.put("autoLobby", settings.autoLobby);
        s.put("modeKey", settings.modeKey);
        s.put("hintsInMatch", settings.hintsInMatch);
        s.put("cursorAuto", settings.cursorAuto);
        s.put("autoLandscape", settings.autoLandscape);
        m.put("settings", s);
        List<Object> a = new ArrayList<Object>();
        for (Item it : items) a.add(it.toMap());
        m.put("items", a);
        return m;
    }

    public static Profile fromMap(Map<String, Object> m) {
        Profile p = new Profile();
        p.name = Json.str(m, "name", "Default");
        Map<String, Object> s = Json.obj(m.get("settings"));
        Settings d = new Settings();
        Settings t = p.settings;
        t.sensX = clamp(Json.num(s, "sensX", d.sensX), 0.05, 20);
        t.sensY = clamp(Json.num(s, "sensY", d.sensY), 0.05, 20);
        t.lookIdleMs = (int) clamp(Json.num(s, "lookIdleMs", d.lookIdleMs), 20, 2000);
        t.tapMs = (int) clamp(Json.num(s, "tapMs", d.tapMs), 10, 500);
        t.pauseKey = Json.str(s, "pauseKey", d.pauseKey);
        t.cursorKey = Json.str(s, "cursorKey", d.cursorKey);
        t.cursorMode = Json.str(s, "cursorMode", d.cursorMode);
        t.cursorSpeed = clamp(Json.num(s, "cursorSpeed", d.cursorSpeed), 0.1, 10);
        t.cursorStyle = Json.str(s, "cursorStyle", d.cursorStyle);
        t.cursorColor = Json.str(s, "cursorColor", d.cursorColor);
        t.cursorSize = (int) clamp(Json.num(s, "cursorSize", d.cursorSize), 8, 96);
        t.cursorAlpha = (int) clamp(Json.num(s, "cursorAlpha", d.cursorAlpha), 40, 255);
        t.hints = Json.bool(s, "hints", d.hints);
        t.grabMouse = Json.bool(s, "grabMouse", d.grabMouse);
        t.grabKeyboard = Json.bool(s, "grabKeyboard", d.grabKeyboard);
        t.pollHz = (int) clamp(Json.num(s, "pollHz", d.pollHz), 0, 8000);
        t.hintColor = Json.str(s, "hintColor", d.hintColor);
        t.hintAlpha = (int) clamp(Json.num(s, "hintAlpha", d.hintAlpha), 20, 255);
        t.typeKey = Json.str(s, "typeKey", d.typeKey);
        t.showTouches = Json.bool(s, "showTouches", d.showTouches);
        t.autoLobby = Json.bool(s, "autoLobby", d.autoLobby);
        t.modeKey = Json.str(s, "modeKey", d.modeKey);
        t.hintsInMatch = Json.bool(s, "hintsInMatch", d.hintsInMatch);
        t.cursorAuto = Json.bool(s, "cursorAuto", d.cursorAuto);
        t.autoLandscape = Json.bool(s, "autoLandscape", d.autoLandscape);
        for (Object o : Json.arr(m.get("items"))) p.items.add(Item.fromMap(Json.obj(o)));
        return p;
    }

    public String toJson() {
        return Json.write(toMap());
    }

    public String toPrettyJson() {
        return Json.pretty(toMap());
    }

    public static Profile fromJson(String text) {
        return fromMap(Json.obj(Json.parse(text)));
    }

    public Profile copy() {
        return fromMap(toMap());
    }

    private static Item tap(String key, String mode, double x, double y) {
        Item it = new Item();
        it.type = "tap";
        it.key = key;
        it.mode = mode;
        it.x = x;
        it.y = y;
        it.r = 0.045;
        return it;
    }

    /** A starting layout for a typical shooter. The user moves everything in the editor. */
    public static Profile defaultProfile() {
        Profile p = new Profile();
        Item st = new Item();
        st.type = "stick";
        st.x = 0.16;
        st.y = 0.70;
        st.r = 0.11;
        Item lk = new Item();
        lk.type = "look";
        lk.x = 0.72;
        lk.y = 0.45;
        lk.r = 0.20;
        p.items.add(st);
        p.items.add(lk);
        p.items.add(tap("MOUSE_LEFT", "hold", 0.88, 0.70));     // fire
        p.items.add(tap("MOUSE_RIGHT", "toggle", 0.80, 0.52));  // aim
        p.items.add(tap("SPACE", "tap", 0.93, 0.50));           // jump
        p.items.add(tap("LEFTCTRL", "tap", 0.82, 0.86));        // crouch
        p.items.add(tap("R", "tap", 0.70, 0.84));               // reload
        p.items.add(tap("F", "tap", 0.62, 0.62));               // interact
        p.items.add(tap("LEFTSHIFT", "toggle", 0.26, 0.48));    // sprint
        return p;
    }
}
