// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The brain: turns keyboard / mouse events into fingers on the screen (through Touch).
 * No Android classes in here, so it can be tested on a computer. All methods are safe to call from several threads.
 *
 * Modes: OFF (not mapping), GAME (keys and mouse look work: the match), CURSOR (the mouse moves a pointer while you hold the pointer key),
 * LOBBY (the pointer stays: menus and lobby, left click = tap; W/A/S/D or the mode key start the match),
 * PAUSED (the devices go back to Android), TYPING (the keyboard types into the game, like on a PC).
 *
 * Components (Profile.Item.type): tap, stick, look, macro, swipe, wheel, aim, freelook, turbo, act, recoil.
 */
public final class Engine {
    public static final int OFF = 0, GAME = 1, CURSOR = 2, PAUSED = 3, TYPING = 4, LOBBY = 5;

    public interface Host {
        void cursor(float x, float y, boolean visible);

        void mode(int mode);

        void learned(int code);

        /** Take the keyboard / mouse away from Android (true) or give them back (false). */
        void grab(boolean on);

        void log(String line);

        /** Press (true) or release (false) an Android key (android.view.KeyEvent number): music keys, home, back, typing. */
        default void sendKey(int androidKey, boolean down) {
        }
    }

    // what a Run does
    private static final int K_TAP = 1, K_STICK = 2, K_MACRO = 3, K_SWIPE = 4, K_WHEEL = 5, K_AIM = 6, K_FREE = 7, K_TURBO = 8, K_ACT = 9, K_RECOIL = 10;

    private final Touch touch;
    private final Host host;
    private final Clock clock;

    private Profile profile = Profile.defaultProfile();
    private int w = 1920, h = 1080;
    private boolean active, paused, cursorOn, learning, grabbed, typing, lobby;
    private int pauseCode = KeyCodes.code("GRAVE"), cursorCode = KeyCodes.code("LEFTALT"), typeCode = -1, modeCode = -1;
    private boolean cursorHold = true;
    private final boolean[] down = new boolean[KeyCodes.MAX];
    private final Set<Integer> heldAndroid = new HashSet<Integer>();

    /** One finger that is pushed around by mouse movement inside a circle: the camera. */
    private final class Cam {
        int slot = -1;
        double x, y, pendX, pendY;
        long lastMove;

        void add(double dx, double dy) {
            pendX += dx;
            pendY += dy;
            lastMove = clock.now();
        }

        void lift() {
            if (slot >= 0) touch.up(slot);
            slot = -1;
            pendX = pendY = 0;
        }

        void forget() {
            slot = -1;
            pendX = pendY = 0;
        }

        void step(long now, double cx, double cy, double radius, int idleMs) {
            if (pendX != 0 || pendY != 0) {
                if (slot < 0) {
                    slot = touch.down((float) cx, (float) cy);
                    x = cx;
                    y = cy;
                }
                if (slot >= 0) {
                    x += pendX;
                    y += pendY;
                    touch.move(slot, (float) x, (float) y);
                    if (Math.hypot(x - cx, y - cy) > radius) {
                        // the finger left its circle: lift it and put it down in the middle again (the camera keeps turning)
                        touch.up(slot);
                        slot = touch.down((float) cx, (float) cy);
                        x = cx;
                        y = cy;
                    }
                }
                pendX = pendY = 0;
            } else if (slot >= 0 && now - lastMove > idleMs) {
                touch.up(slot);
                slot = -1;
            }
        }
    }

    private static final class Run {
        Profile.Item item;
        int kind;
        int code = -1, up = -1, left = -1, dn = -1, right = -1, stop = -1, akey = -1;
        int slot = -1;
        MacroRun runner;
        Macro macro;
        boolean on;                          // turbo running / free look held / recoil held / action key held
        // swipe and wheel: the glide
        boolean glide, lift;
        long t0;
        int gms;
        double gx1, gy1, gx2, gy2;
        // turbo
        long nextTap, tapEnd;
        // recoil
        long lastAt;
        // aim
        double ax, ay;
        // free look
        Cam cam;
    }

    private final List<Run> runs = new ArrayList<Run>();
    private Profile.Item look;
    private final Cam lookCam = new Cam();

    // limited mouse polling
    private int mvX, mvY;
    private long lastFlush = Long.MIN_VALUE / 2;

    // the pointer
    private double curX = 960, curY = 540;
    private int curSlot = -1;
    private boolean curDirty;
    private long lastCursorReport;

    private static final class Later {
        long at;
        Run run;
        int code;
    }

    private final List<Later> later = new ArrayList<Later>();

    public Engine(Touch touch, Host host, Clock clock) {
        this.touch = touch;
        this.host = host;
        this.clock = clock;
        compile();
    }

    // ---------------------------------------------------------------- set up

    public synchronized void setProfile(Profile p) {
        releaseAll();
        profile = p == null ? Profile.defaultProfile() : p;
        compile();
        applyState();
        if (active && !paused && lobby) enterCursor();       // a changed profile must not throw you out of the lobby
    }

    public synchronized void setScreen(int width, int height) {
        if (width < 1 || height < 1) return;
        w = width;
        h = height;
        curX = Math.min(curX, w - 1);
        curY = Math.min(curY, h - 1);
    }

    public synchronized void setActive(boolean on) {
        if (on == active) return;
        active = on;
        if (!on) {
            releaseAll();
            typing = false;
            paused = false;
            cursorOn = false;
            lobby = false;
        } else {
            curX = w / 2.0;
            curY = h / 2.0;
        }
        applyState();
        if (on && profile.settings.autoLobby) enterLobby();
    }

    public synchronized void setPaused(boolean p) {
        if (p == paused) return;
        paused = p;
        if (p) {
            releaseAll();
            typing = false;
        }
        applyState();
        if (!p && active && lobby) enterCursor();
    }

    public synchronized void learn(boolean on) {
        learning = on;
    }

    /** Switch "type with the keyboard" on or off (the in-game menu does this). */
    public synchronized void setTyping(boolean on) {
        if (!active || paused) return;
        if (on) enterTyping();
        else exitTyping();
    }

    /** Lobby (true): the pointer stays and the mouse clicks. Match (false): the mouse turns the camera. */
    public synchronized void setLobby(boolean on) {
        if (!active || paused || typing) return;
        if (on) enterLobby();
        else exitLobby();
    }

    public synchronized int mode() {
        if (!active) return OFF;
        if (paused) return PAUSED;
        if (typing) return TYPING;
        if (lobby) return LOBBY;
        return cursorOn ? CURSOR : GAME;
    }

    private static int kindOf(String type) {
        switch (type) {
            case "tap": return K_TAP;
            case "stick": return K_STICK;
            case "macro": return K_MACRO;
            case "swipe": return K_SWIPE;
            case "wheel": return K_WHEEL;
            case "aim": return K_AIM;
            case "freelook": return K_FREE;
            case "turbo": return K_TURBO;
            case "act": return K_ACT;
            case "recoil": return K_RECOIL;
            default: return 0;
        }
    }

    private void compile() {
        runs.clear();
        look = null;
        Profile.Settings s = profile.settings;
        pauseCode = KeyCodes.code(s.pauseKey);
        cursorCode = KeyCodes.code(s.cursorKey);
        typeCode = KeyCodes.code(s.typeKey);
        modeCode = KeyCodes.code(s.modeKey);
        cursorHold = !"toggle".equals(s.cursorMode);
        for (Profile.Item it : profile.items) {
            if (it.type.equals("look")) {
                if (look == null) look = it;
                continue;
            }
            int kind = kindOf(it.type);
            if (kind == 0) continue;
            Run r = new Run();
            r.item = it;
            r.kind = kind;
            switch (kind) {
                case K_STICK:
                    r.up = KeyCodes.code(it.up);
                    r.left = KeyCodes.code(it.left);
                    r.dn = KeyCodes.code(it.down);
                    r.right = KeyCodes.code(it.right);
                    break;
                case K_MACRO:
                    r.code = KeyCodes.code(it.key);
                    r.stop = KeyCodes.code(it.stopKey);
                    r.macro = Macro.parse(it.script, s.tapMs);
                    for (String e : r.macro.errors) host.log("macro " + it.key + ": cannot read " + e);
                    break;
                case K_ACT:
                    r.code = KeyCodes.code(it.key);
                    r.akey = AndroidKeys.action(it.action);
                    break;
                case K_FREE:
                    r.code = KeyCodes.code(it.key);
                    r.cam = new Cam();
                    break;
                case K_WHEEL:
                    break;
                default:
                    r.code = KeyCodes.code(it.key);
                    break;
            }
            runs.add(r);
        }
    }

    private void applyState() {
        boolean on = active && !paused;
        if (on != grabbed) {
            grabbed = on;
            host.grab(on);
        }
        host.mode(mode());
        if (!(active && !paused && cursorOn)) host.cursor((float) curX, (float) curY, false);
    }

    // ---------------------------------------------------------------- helpers

    private float px(double nx) {
        return (float) (nx * w);
    }

    private float py(double ny) {
        return (float) (ny * h);
    }

    private double rad(double r) {
        return r * Math.min(w, h);
    }

    private void releaseAll() {
        for (Run r : runs) {
            if (r.runner != null) {
                r.runner.release();
                r.runner = null;
            }
            if (r.kind == K_ACT && r.on && r.akey > 0) host.sendKey(r.akey, false);
            r.slot = -1;
            r.on = false;
            r.glide = false;
            if (r.cam != null) r.cam.forget();
        }
        later.clear();
        lookCam.forget();
        mvX = mvY = 0;
        curSlot = -1;
        touch.releaseAll();
        java.util.Arrays.fill(down, false);
        stopTypingKeys();
        if (cursorOn) {
            cursorOn = false;
            host.cursor((float) curX, (float) curY, false);
        }
    }

    // ---------------------------------------------------------------- keyboard and mouse buttons

    /** value: 1 pressed, 0 released (auto-repeat must not be passed in). */
    public synchronized void key(int code, int value) {
        if (code < 0 || code >= KeyCodes.MAX) return;
        if (learning && value == 1) {
            learning = false;
            host.learned(code);
            return;
        }
        if (!active) return;
        if (typing && !paused) {
            typingKey(code, value);
            return;
        }

        if (code == pauseCode) {
            if (value == 1) {
                paused = !paused;
                if (paused) releaseAll();
                applyState();
            }
            return;
        }
        if (paused) return;

        if (typeCode >= 0 && code == typeCode) {
            if (value == 1) enterTyping();
            return;
        }

        if (modeCode >= 0 && code == modeCode) {
            if (value == 1) {
                if (lobby) exitLobby();
                else enterLobby();
            }
            return;
        }
        if (lobby) {
            if (code == cursorCode) return;                                    // in the lobby the pointer is always there
            if (value == 1 && startsMatch(code)) exitLobby();                  // then the key goes on to the game
        }

        if (code == cursorCode) {
            if (cursorHold) {
                if (value == 1) enterCursor();
                else exitCursor();
            } else if (value == 1) {
                if (cursorOn) exitCursor();
                else enterCursor();
            }
            return;
        }

        if (value == 0) {
            if (!down[code]) {
                if (code == KeyCodes.BTN_LEFT && curSlot >= 0) {
                    touch.up(curSlot);
                    curSlot = -1;
                }
                return;
            }
            down[code] = false;
            if (code == KeyCodes.BTN_LEFT && curSlot >= 0) {
                touch.up(curSlot);
                curSlot = -1;
                return;
            }
            release(code);
            return;
        }
        if (down[code]) return;
        down[code] = true;
        if (cursorOn && code == KeyCodes.BTN_LEFT) {
            curSlot = touch.down((float) curX, (float) curY);
            return;
        }
        press(code);
    }

    /** One notch of the mouse wheel: dir > 0 up, dir < 0 down. Acts like a very short key press, and glides the "wheel" components. */
    public synchronized void wheel(int dir) {
        int code = dir > 0 ? KeyCodes.WHEEL_UP : KeyCodes.WHEEL_DOWN;
        if (learning) {
            learning = false;
            host.learned(code);
            return;
        }
        if (!active || paused || typing || down[code]) return;
        down[code] = true;
        press(code);
        Later l = new Later();
        l.at = clock.now() + profile.settings.tapMs;
        l.code = code;
        later.add(l);
        for (Run r : runs) {
            if (r.kind == K_WHEEL) wheelGlide(r, dir);
        }
    }

    private void wheelGlide(Run r, int dir) {
        if (r.slot >= 0) return;                         // still busy with the last notch
        double sign = (dir > 0 ? 1 : -1) * ("invert".equals(r.item.mode) ? -1 : 1);
        r.gx1 = r.gx2 = r.item.x * w;
        r.gy1 = r.item.y * h;
        r.gy2 = r.gy1 + sign * rad(r.item.r);
        r.gms = r.item.ms > 0 ? r.item.ms : 120;
        r.lift = true;
        r.slot = touch.down((float) r.gx1, (float) r.gy1);
        if (r.slot >= 0) {
            r.glide = true;
            r.t0 = clock.now();
        }
    }

    private void press(int code) {
        for (Run r : runs) {
            switch (r.kind) {
                case K_TAP:
                    if (r.code == code) tapPress(r);
                    break;
                case K_STICK:
                    if (code == r.up || code == r.left || code == r.dn || code == r.right) stickUpdate(r);
                    break;
                case K_MACRO:
                    if (r.code == code) macroPress(r);
                    if (r.stop >= 0 && r.stop == code && r.runner != null) {
                        r.runner.release();
                        r.runner = null;
                    }
                    break;
                case K_SWIPE:
                    if (r.code == code) swipePress(r);
                    break;
                case K_AIM:
                    if (r.code == code) aimPress(r);
                    break;
                case K_FREE:
                    if (r.code == code) {
                        r.on = true;
                        lookCam.lift();
                        r.cam.lift();
                    }
                    break;
                case K_TURBO:
                    if (r.code == code) turboPress(r);
                    break;
                case K_ACT:
                    if (r.code == code && r.akey > 0) {
                        r.on = true;
                        host.sendKey(r.akey, true);
                    }
                    break;
                case K_RECOIL:
                    if (r.code == code) {
                        r.on = true;
                        r.lastAt = clock.now();
                    }
                    break;
                default:
                    break;
            }
        }
    }

    private void release(int code) {
        for (Run r : runs) {
            switch (r.kind) {
                case K_TAP:
                    if (r.code == code && "hold".equals(r.item.mode) && r.slot >= 0) {
                        touch.up(r.slot);
                        r.slot = -1;
                    }
                    break;
                case K_STICK:
                    if (code == r.up || code == r.left || code == r.dn || code == r.right) stickUpdate(r);
                    break;
                case K_MACRO:
                    if (r.code == code) macroRelease(r);
                    break;
                case K_SWIPE:
                    if (r.code == code && r.slot >= 0 && !r.lift) {
                        touch.up(r.slot);                // "hold": the finger stays at the end until the key goes up
                        r.slot = -1;
                        r.glide = false;
                    }
                    break;
                case K_AIM:
                    if (r.code == code && r.slot >= 0) {
                        touch.up(r.slot);
                        r.slot = -1;
                    }
                    break;
                case K_FREE:
                    if (r.code == code && r.on) {
                        r.on = false;
                        r.cam.lift();
                    }
                    break;
                case K_TURBO:
                    if (r.code == code && !"toggle".equals(r.item.mode)) {
                        r.on = false;
                        turboStop(r);
                    }
                    break;
                case K_ACT:
                    if (r.code == code && r.on) {
                        r.on = false;
                        if (r.akey > 0) host.sendKey(r.akey, false);
                    }
                    break;
                case K_RECOIL:
                    if (r.code == code) r.on = false;
                    break;
                default:
                    break;
            }
        }
    }

    private void tapPress(Run r) {
        String mode = r.item.mode;
        if ("toggle".equals(mode)) {
            if (r.slot >= 0) {
                touch.up(r.slot);
                r.slot = -1;
            } else {
                r.slot = touch.down(px(r.item.x), py(r.item.y));
            }
        } else if ("tap".equals(mode)) {
            if (r.slot >= 0) return;
            r.slot = touch.down(px(r.item.x), py(r.item.y));
            if (r.slot >= 0) {
                Later l = new Later();
                l.at = clock.now() + profile.settings.tapMs;
                l.run = r;
                later.add(l);
            }
        } else {
            if (r.slot < 0) r.slot = touch.down(px(r.item.x), py(r.item.y));
        }
    }

    private void stickUpdate(Run r) {
        int dx = (r.right >= 0 && down[r.right] ? 1 : 0) - (r.left >= 0 && down[r.left] ? 1 : 0);
        int dy = (r.dn >= 0 && down[r.dn] ? 1 : 0) - (r.up >= 0 && down[r.up] ? 1 : 0);
        if (dx == 0 && dy == 0) {
            if (r.slot >= 0) {
                touch.up(r.slot);
                r.slot = -1;
            }
            return;
        }
        double len = Math.sqrt(dx * dx + dy * dy);
        double rr = rad(r.item.r);
        float tx = (float) (r.item.x * w + dx / len * rr);
        float ty = (float) (r.item.y * h + dy / len * rr);
        if (r.slot < 0) {
            r.slot = touch.down(px(r.item.x), py(r.item.y));
        }
        if (r.slot >= 0) touch.move(r.slot, tx, ty);
    }

    // ---- swipe: a finger that glides from one place to another

    private void swipePress(Run r) {
        if (r.slot >= 0) return;
        Profile.Item it = r.item;
        r.gx1 = it.x * w;
        r.gy1 = it.y * h;
        r.gx2 = it.x2 * w;
        r.gy2 = it.y2 * h;
        r.gms = it.ms > 0 ? it.ms : 150;
        r.lift = !"hold".equals(it.mode);
        r.slot = touch.down((float) r.gx1, (float) r.gy1);
        if (r.slot >= 0) {
            r.glide = true;
            r.t0 = clock.now();
        }
    }

    private void glideStep(Run r, long now) {
        double f = r.gms <= 0 ? 1 : Math.min(1.0, (now - r.t0) / (double) r.gms);
        touch.move(r.slot, (float) (r.gx1 + (r.gx2 - r.gx1) * f), (float) (r.gy1 + (r.gy2 - r.gy1) * f));
        if (f < 1.0) return;
        r.glide = false;
        if (r.lift) {
            touch.up(r.slot);
            r.slot = -1;
        }
    }

    // ---- aim: a finger on a skill button that the mouse moves inside a circle

    private void aimPress(Run r) {
        if (r.slot >= 0) return;
        r.ax = r.item.x * w;
        r.ay = r.item.y * h;
        r.slot = touch.down((float) r.ax, (float) r.ay);
    }

    private boolean aimMove(int dx, int dy) {
        boolean any = false;
        Profile.Settings s = profile.settings;
        for (Run r : runs) {
            if (r.kind != K_AIM || r.slot < 0) continue;
            any = true;
            double cx = r.item.x * w, cy = r.item.y * h, rr = rad(r.item.r);
            r.ax += dx * s.sensX * r.item.scale;
            r.ay += dy * s.sensY * r.item.scale;
            double d = Math.hypot(r.ax - cx, r.ay - cy);
            if (d > rr) {
                r.ax = cx + (r.ax - cx) * rr / d;
                r.ay = cy + (r.ay - cy) * rr / d;
            }
            touch.move(r.slot, (float) r.ax, (float) r.ay);
        }
        return any;
    }

    // ---- turbo: taps again and again

    private int turboPeriod(Run r) {
        int p = r.item.ms > 0 ? r.item.ms : 100;
        return Math.max(p, profile.settings.tapMs + 5);
    }

    private void turboFire(Run r, long now) {
        if (r.slot < 0) {
            r.slot = touch.down(px(r.item.x), py(r.item.y));
            r.tapEnd = now + profile.settings.tapMs;
        }
        r.nextTap = now + turboPeriod(r);
    }

    private void turboStop(Run r) {
        if (r.slot >= 0) {
            touch.up(r.slot);
            r.slot = -1;
        }
    }

    private void turboPress(Run r) {
        if ("toggle".equals(r.item.mode)) {
            r.on = !r.on;
        } else {
            r.on = true;
        }
        if (r.on) turboFire(r, clock.now());
        else turboStop(r);
    }

    // ---- macros

    private void macroPress(Run r) {
        String trig = r.item.trigger;
        if ("toggle".equals(trig)) {
            if (r.runner != null) {
                r.runner.release();
                r.runner = null;
            } else {
                r.runner = new MacroRun(r.macro, true);
            }
        } else if ("hold".equals(trig) || "loop".equals(trig)) {
            if (r.runner == null) r.runner = new MacroRun(r.macro, true);
        } else if ("release".equals(trig)) {
            // runs when the key goes up
        } else if (r.runner == null) {
            r.runner = new MacroRun(r.macro, false);      // press, both
        }
    }

    private void macroRelease(Run r) {
        String trig = r.item.trigger;
        if ("hold".equals(trig) || "loop".equals(trig)) {
            if (r.runner != null) {
                r.runner.release();
                r.runner = null;
            }
        } else if ("release".equals(trig) || "both".equals(trig)) {
            if (r.runner != null) r.runner.release();
            r.runner = new MacroRun(r.macro, false);
        }
    }

    // ---------------------------------------------------------------- the pointer

    /** Walking (W / A / S / D or whatever your joystick uses) means the match has started. */
    private boolean startsMatch(int code) {
        if (!profile.settings.autoLobby) return false;
        for (Run r : runs) {
            if (r.kind == K_STICK && (code == r.up || code == r.left || code == r.dn || code == r.right)) return true;
        }
        return false;
    }

    private void enterLobby() {
        if (lobby && cursorOn) return;
        releaseAll();
        lobby = true;
        enterCursor();
    }

    private void exitLobby() {
        if (!lobby) return;
        lobby = false;
        exitCursor();
    }

    private void enterCursor() {
        if (cursorOn) return;
        cursorOn = true;
        lookCam.lift();
        for (Run r : runs) {
            if (r.cam != null) r.cam.lift();
        }
        host.cursor((float) curX, (float) curY, true);
        host.mode(mode());
    }

    private void exitCursor() {
        if (!cursorOn) return;
        cursorOn = false;
        if (curSlot >= 0) {
            touch.up(curSlot);
            curSlot = -1;
        }
        host.cursor((float) curX, (float) curY, false);
        host.mode(mode());
    }

    // ---------------------------------------------------------------- typing

    private void enterTyping() {
        if (typing) return;
        releaseAll();
        typing = true;
        applyState();
    }

    private void exitTyping() {
        if (!typing) return;
        stopTypingKeys();
        typing = false;
        applyState();
        if (lobby) enterCursor();
    }

    private void stopTypingKeys() {
        for (Integer k : heldAndroid) host.sendKey(k, false);
        heldAndroid.clear();
    }

    private void typingKey(int code, int value) {
        int ak = AndroidKeys.map(code);
        boolean esc = code == 1;
        if (value == 1 && (esc || (typeCode >= 0 && code == typeCode))) {
            if (!esc && ak > 0) {
                host.sendKey(ak, true);
                host.sendKey(ak, false);
            }
            exitTyping();
            return;
        }
        if (ak <= 0) return;
        if (value == 1) {
            heldAndroid.add(ak);
            host.sendKey(ak, true);
        } else if (heldAndroid.remove(ak)) {
            host.sendKey(ak, false);
        }
    }

    // ---------------------------------------------------------------- mouse movement

    public synchronized void mouseMove(int dx, int dy) {
        if (!active || paused || typing) return;
        if (profile.settings.pollHz > 0) {
            mvX += dx;
            mvY += dy;
            flushMove(clock.now());
            return;
        }
        applyMove(dx, dy);
    }

    /** With a polling limit: hands the collected movement on, at most pollHz times a second. */
    private void flushMove(long now) {
        if (mvX == 0 && mvY == 0) return;
        int hz = profile.settings.pollHz;
        if (hz > 0 && now - lastFlush < 1000 / hz) return;
        lastFlush = now;
        int dx = mvX, dy = mvY;
        mvX = mvY = 0;
        applyMove(dx, dy);
    }

    private void applyMove(int dx, int dy) {
        Profile.Settings s = profile.settings;
        if (cursorOn) {
            double sp = s.cursorSpeed;
            curX = Math.max(0, Math.min(w - 1, curX + dx * sp));
            curY = Math.max(0, Math.min(h - 1, curY + dy * sp));
            if (curSlot >= 0) touch.move(curSlot, (float) curX, (float) curY);
            curDirty = true;
            return;
        }
        if (aimMove(dx, dy)) return;
        for (Run r : runs) {
            if (r.kind == K_FREE && r.on) {
                r.cam.add(dx * s.sensX * r.item.scale, dy * s.sensY * r.item.scale);
                return;
            }
        }
        if (look != null) lookCam.add(dx * s.sensX, dy * s.sensY);
    }

    // ---------------------------------------------------------------- the clock: call about every 8 ms

    public synchronized void tick() {
        long now = clock.now();
        if (!later.isEmpty()) {
            for (int k = later.size() - 1; k >= 0; k--) {
                Later l = later.get(k);
                if (now < l.at) continue;
                later.remove(k);
                if (l.run != null) {
                    if (l.run.slot >= 0) touch.up(l.run.slot);
                    l.run.slot = -1;
                } else if (down[l.code]) {
                    down[l.code] = false;
                    release(l.code);
                }
            }
        }
        if (!active || paused) return;

        flushMove(now);

        for (Run r : runs) {
            if (r.kind != K_RECOIL || !r.on) continue;
            if (look != null && !cursorOn) {
                long dt = Math.min(now - r.lastAt, 50);
                if (dt > 0) lookCam.add(r.item.vx * dt / 1000.0, r.item.vy * dt / 1000.0);
            }
            r.lastAt = now;
        }

        if (!cursorOn && look != null) {
            lookCam.step(now, look.x * w, look.y * h, rad(look.r), profile.settings.lookIdleMs);
        }

        for (Run r : runs) {
            switch (r.kind) {
                case K_FREE:
                    if (!cursorOn) r.cam.step(now, r.item.x * w, r.item.y * h, rad(r.item.r), profile.settings.lookIdleMs);
                    break;
                case K_SWIPE:
                case K_WHEEL:
                    if (r.glide && r.slot >= 0) glideStep(r, now);
                    break;
                case K_TURBO:
                    if (r.on) {
                        if (r.slot >= 0 && now >= r.tapEnd) {
                            touch.up(r.slot);
                            r.slot = -1;
                        }
                        if (r.slot < 0 && now >= r.nextTap) turboFire(r, now);
                    }
                    break;
                default:
                    break;
            }
            if (r.runner != null && !r.runner.advance(now)) r.runner = null;
        }

        if (cursorOn && curDirty && now - lastCursorReport >= 16) {
            curDirty = false;
            lastCursorReport = now;
            host.cursor((float) curX, (float) curY, true);
        }
    }

    // ---------------------------------------------------------------- macros

    private final class MacroRun {
        final Macro m;
        final boolean loop;
        int pc, phase, slot = -1;
        long t0, cycleStart = -1;
        final Map<String, Integer> held = new HashMap<String, Integer>();

        MacroRun(Macro m, boolean loop) {
            this.m = m;
            this.loop = loop;
        }

        /** Returns false when the macro is finished. */
        boolean advance(long now) {
            if (cycleStart < 0) cycleStart = now;
            for (int guard = 0; guard < 1000; guard++) {
                if (m.steps.isEmpty()) return false;
                if (pc >= m.steps.size()) {
                    if (!loop) {
                        release();
                        return false;
                    }
                    pc = 0;
                    phase = 0;
                    if (now - cycleStart < 10) {
                        cycleStart = now;
                        return true;          // a loop of zero-time steps: go on in the next tick
                    }
                    cycleStart = now;
                }
                Macro.Step s = m.steps.get(pc);
                switch (s.type) {
                    case Macro.WAIT:
                        if (phase == 0) { t0 = now; phase = 1; }
                        if (now - t0 < s.ms) return true;
                        pc++;
                        phase = 0;
                        break;
                    case Macro.TAP:
                        if (phase == 0) {
                            slot = touch.down(px(s.x1), py(s.y1));
                            t0 = now;
                            phase = 1;
                        }
                        if (now - t0 < s.ms) return true;
                        if (slot >= 0) touch.up(slot);
                        slot = -1;
                        pc++;
                        phase = 0;
                        break;
                    case Macro.SWIPE: {
                        if (phase == 0) {
                            slot = touch.down(px(s.x1), py(s.y1));
                            t0 = now;
                            phase = 1;
                            return true;
                        }
                        double f = s.ms <= 0 ? 1 : Math.min(1.0, (now - t0) / (double) s.ms);
                        if (slot >= 0) touch.move(slot, (float) (px(s.x1) + (px(s.x2) - px(s.x1)) * f), (float) (py(s.y1) + (py(s.y2) - py(s.y1)) * f));
                        if (f < 1.0) return true;
                        if (slot >= 0) touch.up(slot);
                        slot = -1;
                        pc++;
                        phase = 0;
                        break;
                    }
                    case Macro.DOWN: {
                        String k = s.x1 + "," + s.y1;
                        if (!held.containsKey(k)) {
                            int sl = touch.down(px(s.x1), py(s.y1));
                            if (sl >= 0) held.put(k, sl);
                        }
                        pc++;
                        break;
                    }
                    case Macro.UP: {
                        Integer sl = held.remove(s.x1 + "," + s.y1);
                        if (sl != null) touch.up(sl);
                        pc++;
                        break;
                    }
                    default:
                        pc++;
                }
            }
            return true;
        }

        void release() {
            if (slot >= 0) touch.up(slot);
            slot = -1;
            for (Integer sl : held.values()) touch.up(sl);
            held.clear();
        }
    }
}
