// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The brain: turns keyboard / mouse events into fingers on the screen (through Touch).
 * No Android classes in here, so it can be tested on a computer. All methods are safe to call from several threads.
 *
 * Modes: OFF (not mapping), GAME (keys and mouse look work), CURSOR (the mouse moves a pointer, left click = tap), PAUSED (the devices go back to Android).
 */
public final class Engine {
    public static final int OFF = 0, GAME = 1, CURSOR = 2, PAUSED = 3;

    public interface Host {
        void cursor(float x, float y, boolean visible);

        void mode(int mode);

        void learned(int code);

        /** Take the keyboard / mouse away from Android (true) or give them back (false). */
        void grab(boolean on);

        void log(String line);
    }

    private final Touch touch;
    private final Host host;
    private final Clock clock;

    private Profile profile = Profile.defaultProfile();
    private int w = 1920, h = 1080;
    private boolean active, paused, cursorOn, learning, grabbed;
    private int pauseCode = KeyCodes.code("GRAVE"), cursorCode = KeyCodes.code("LEFTALT");
    private boolean cursorHold = true;
    private final boolean[] down = new boolean[KeyCodes.MAX];

    private static final class Run {
        Profile.Item item;
        int code = -1, up = -1, left = -1, dn = -1, right = -1;
        int slot = -1;
        MacroRun runner;
        Macro macro;
    }

    private final List<Run> runs = new ArrayList<Run>();
    private Profile.Item look;

    // the camera finger
    private int lookSlot = -1;
    private double lookX, lookY, pendX, pendY;
    private long lastLookMove;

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
            paused = false;
            cursorOn = false;
        } else {
            curX = w / 2.0;
            curY = h / 2.0;
        }
        applyState();
    }

    public synchronized void setPaused(boolean p) {
        if (p == paused) return;
        paused = p;
        if (p) releaseAll();
        applyState();
    }

    public synchronized void learn(boolean on) {
        learning = on;
    }

    public synchronized int mode() {
        if (!active) return OFF;
        if (paused) return PAUSED;
        return cursorOn ? CURSOR : GAME;
    }

    private void compile() {
        runs.clear();
        look = null;
        Profile.Settings s = profile.settings;
        pauseCode = KeyCodes.code(s.pauseKey);
        cursorCode = KeyCodes.code(s.cursorKey);
        cursorHold = !"toggle".equals(s.cursorMode);
        for (Profile.Item it : profile.items) {
            if (it.type.equals("look")) {
                if (look == null) look = it;
                continue;
            }
            Run r = new Run();
            r.item = it;
            if (it.type.equals("tap")) {
                r.code = KeyCodes.code(it.key);
            } else if (it.type.equals("stick")) {
                r.up = KeyCodes.code(it.up);
                r.left = KeyCodes.code(it.left);
                r.dn = KeyCodes.code(it.down);
                r.right = KeyCodes.code(it.right);
            } else if (it.type.equals("macro")) {
                r.code = KeyCodes.code(it.key);
                r.macro = Macro.parse(it.script, s.tapMs);
                for (String e : r.macro.errors) host.log("macro " + it.key + ": cannot read " + e);
            } else {
                continue;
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
            r.slot = -1;
        }
        later.clear();
        lookSlot = -1;
        pendX = pendY = 0;
        curSlot = -1;
        touch.releaseAll();
        java.util.Arrays.fill(down, false);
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

        if (code == pauseCode) {
            if (value == 1) {
                paused = !paused;
                if (paused) releaseAll();
                applyState();
            }
            return;
        }
        if (paused) return;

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

    /** One notch of the mouse wheel: dir > 0 up, dir < 0 down. Acts like a very short key press. */
    public synchronized void wheel(int dir) {
        int code = dir > 0 ? KeyCodes.WHEEL_UP : KeyCodes.WHEEL_DOWN;
        if (learning) {
            learning = false;
            host.learned(code);
            return;
        }
        if (!active || paused || down[code]) return;
        down[code] = true;
        press(code);
        Later l = new Later();
        l.at = clock.now() + profile.settings.tapMs;
        l.code = code;
        later.add(l);
    }

    private void press(int code) {
        for (Run r : runs) {
            String t = r.item.type;
            if (t.equals("tap") && r.code == code) {
                tapPress(r);
            } else if (t.equals("stick") && (code == r.up || code == r.left || code == r.dn || code == r.right)) {
                stickUpdate(r);
            } else if (t.equals("macro") && r.code == code) {
                macroPress(r);
            }
        }
    }

    private void release(int code) {
        for (Run r : runs) {
            String t = r.item.type;
            if (t.equals("tap") && r.code == code) {
                if ("hold".equals(r.item.mode) && r.slot >= 0) {
                    touch.up(r.slot);
                    r.slot = -1;
                }
            } else if (t.equals("stick") && (code == r.up || code == r.left || code == r.dn || code == r.right)) {
                stickUpdate(r);
            } else if (t.equals("macro") && r.code == code) {
                if ("hold".equals(r.item.trigger) && r.runner != null) {
                    r.runner.release();
                    r.runner = null;
                }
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

    private void macroPress(Run r) {
        String trig = r.item.trigger;
        if ("toggle".equals(trig)) {
            if (r.runner != null) {
                r.runner.release();
                r.runner = null;
            } else {
                r.runner = new MacroRun(r.macro, true);
            }
        } else if ("hold".equals(trig)) {
            if (r.runner == null) r.runner = new MacroRun(r.macro, true);
        } else if (r.runner == null) {
            r.runner = new MacroRun(r.macro, false);
        }
    }

    // ---------------------------------------------------------------- the pointer

    private void enterCursor() {
        if (cursorOn) return;
        cursorOn = true;
        if (lookSlot >= 0) {
            touch.up(lookSlot);
            lookSlot = -1;
        }
        pendX = pendY = 0;
        host.cursor((float) curX, (float) curY, true);
        host.mode(CURSOR);
    }

    private void exitCursor() {
        if (!cursorOn) return;
        cursorOn = false;
        if (curSlot >= 0) {
            touch.up(curSlot);
            curSlot = -1;
        }
        host.cursor((float) curX, (float) curY, false);
        host.mode(GAME);
    }

    // ---------------------------------------------------------------- mouse movement

    public synchronized void mouseMove(int dx, int dy) {
        if (!active || paused) return;
        if (cursorOn) {
            double sp = profile.settings.cursorSpeed;
            curX = Math.max(0, Math.min(w - 1, curX + dx * sp));
            curY = Math.max(0, Math.min(h - 1, curY + dy * sp));
            if (curSlot >= 0) touch.move(curSlot, (float) curX, (float) curY);
            curDirty = true;
        } else if (look != null) {
            pendX += dx * profile.settings.sensX;
            pendY += dy * profile.settings.sensY;
            lastLookMove = clock.now();
        }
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

        if (!cursorOn && look != null) {
            if (pendX != 0 || pendY != 0) {
                double cx = look.x * w, cy = look.y * h;
                if (lookSlot < 0) {
                    lookSlot = touch.down((float) cx, (float) cy);
                    lookX = cx;
                    lookY = cy;
                }
                if (lookSlot >= 0) {
                    lookX += pendX;
                    lookY += pendY;
                    touch.move(lookSlot, (float) lookX, (float) lookY);
                    if (Math.hypot(lookX - cx, lookY - cy) > rad(look.r)) {
                        // the finger left its circle: lift it and put it down in the middle again (the camera keeps turning)
                        touch.up(lookSlot);
                        lookSlot = touch.down((float) cx, (float) cy);
                        lookX = cx;
                        lookY = cy;
                    }
                }
                pendX = pendY = 0;
            } else if (lookSlot >= 0 && now - lastLookMove > profile.settings.lookIdleMs) {
                touch.up(lookSlot);
                lookSlot = -1;
            }
        }

        for (Run r : runs) {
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
