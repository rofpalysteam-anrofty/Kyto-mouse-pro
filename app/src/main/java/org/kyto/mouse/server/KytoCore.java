// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse.server;

import android.os.RemoteException;
import android.os.SystemClock;

import org.kyto.mouse.core.Clock;
import org.kyto.mouse.core.Engine;
import org.kyto.mouse.core.GameCmd;
import org.kyto.mouse.core.Profile;
import org.kyto.mouse.core.Touch;

/**
 * The real work of the privileged process, whichever way it was started (Shizuku, root, adb). It reads the USB mouse / keyboard,
 * runs the Engine and injects the touches. The way to talk to it (binder or socket) is somebody else's job.
 */
public final class KytoCore {
    public interface Events {
        void cursor(float x, float y, boolean visible);

        void mode(int mode);

        void learned(int code);

        void log(String line);

        void devices(int mice, int keyboards);
    }

    private final Clock clock = new Clock() {
        @Override
        public long now() {
            return SystemClock.uptimeMillis();
        }
    };

    private volatile Events cb;
    private Engine engine;
    private Touch touch;
    private Injector injector;
    private DeviceManager devices;
    private PointerHider pointerHider;
    private volatile Profile profile = Profile.defaultProfile();
    private volatile boolean alive = true;
    private String injectError = "";
    private volatile String lastLog = "";

    public KytoCore() {
    }

    private void log(String s) {
        lastLog = s;
        Events c = cb;
        if (c == null) return;
        try {
            c.log(s);
        } catch (Throwable ignore) {
        }
    }

    private final Touch.Sink nullSink = new Touch.Sink() {
        @Override
        public void send(int action, int actionIndex, int count, int[] ids, float[] xs, float[] ys, long downTime, long now) {
        }
    };

    private final Touch.Sink sink = new Touch.Sink() {
        @Override
        public void send(int action, int actionIndex, int count, int[] ids, float[] xs, float[] ys, long downTime, long now) {
            Injector i = injector;
            if (i != null) i.send(action, actionIndex, count, ids, xs, ys, downTime, now);
        }
    };

    private final Engine.Host host = new Engine.Host() {
        @Override
        public void cursor(float x, float y, boolean visible) {
            Events c = cb;
            if (c == null) return;
            try {
                c.cursor(x, y, visible);
            } catch (Throwable ignore) {
            }
        }

        @Override
        public void mode(int mode) {
            Events c = cb;
            if (c == null) return;
            try {
                c.mode(mode);
            } catch (Throwable ignore) {
            }
        }

        @Override
        public void learned(int code) {
            Events c = cb;
            if (c == null) return;
            try {
                c.learned(code);
            } catch (Throwable ignore) {
            }
        }

        @Override
        public void grab(boolean on) {
            DeviceManager d = devices;
            if (d != null) d.setGrab(on, profile.settings.grabMouse, profile.settings.grabKeyboard);
        }

        @Override
        public void log(String line) {
            KytoCore.this.log(line);
        }

        @Override
        public void sendKey(int androidKey, boolean down) {
            Injector i = injector;
            if (i != null) i.key(androidKey, down);
        }
    };

    private final java.util.concurrent.ExecutorService arrowQ = java.util.concurrent.Executors.newSingleThreadExecutor(new java.util.concurrent.ThreadFactory() {
        @Override
        public Thread newThread(Runnable r) {
            Thread t = new Thread(r, "kyto-arrow");
            t.setDaemon(true);
            return t;
        }
    });

    /** Android's own mouse arrow is hidden while a mouse is grabbed (it would only stand still on the screen), and comes back when it is given back. */
    private void arrowChanged() {
        DeviceManager d = devices;
        final boolean on = d != null && d.mouseGrabbed();
        try {
            arrowQ.execute(new Runnable() {
                @Override
                public void run() {
                    try {
                        if (pointerHider == null) pointerHider = PointerHider.create();
                        pointerHider.hide(on);
                    } catch (Throwable ignore) {
                    }
                }
            });
        } catch (Throwable ignore) {
        }
    }

    private void sendDevices() {
        Events c = cb;
        DeviceManager d = devices;
        if (c == null || d == null) return;
        try {
            c.devices(d.mice(), d.keyboards());
        } catch (Throwable ignore) {
        }
    }

    public synchronized void init(String nativeLib, int width, int height, Events callback) {
        cb = callback;
        if (engine != null) {
            engine.setScreen(width, height);
            if (devices != null) devices.forget();
            sendDevices();
            return;
        }
        Native.load(nativeLib);
        try {
            injector = Injector.create();
        } catch (Throwable t) {
            injectError = String.valueOf(t.getMessage());
        }
        touch = new Touch(injector != null ? sink : nullSink, clock);
        engine = new Engine(touch, host, clock);
        engine.setScreen(width, height);
        devices = new DeviceManager(engine, new Runnable() {
            @Override
            public void run() {
                sendDevices();
            }
        });
        devices.setOnGrabChange(new Runnable() {
            @Override
            public void run() {
                arrowChanged();
            }
        });
        devices.start();
        Thread ticker = new Thread(new Runnable() {
            @Override
            public void run() {
                while (alive) {
                    try {
                        engine.tick();
                    } catch (Throwable t) {
                        log("tick: " + t);
                    }
                    try {
                        Thread.sleep(8);
                    } catch (InterruptedException e) {
                        return;
                    }
                }
            }
        }, "kyto-tick");
        ticker.setDaemon(true);
        ticker.start();
        log("service started (" + (injector != null ? "touch: " + injector.how : "NO touch injection") + ", grab: " + (Native.loaded ? "yes" : "no") + ")");
    }

    public void setProfile(String json) {
        try {
            profile = Profile.fromJson(json);
            if (engine != null) engine.setProfile(profile);
            DeviceManager d = devices;
            if (d != null && engine != null) d.setGrab(engine.mode() == Engine.GAME || engine.mode() == Engine.CURSOR || engine.mode() == Engine.LOBBY, profile.settings.grabMouse, profile.settings.grabKeyboard);
        } catch (Throwable t) {
            log("profile: " + t);
        }
    }

    public void setScreen(int width, int height) {
        if (engine != null) engine.setScreen(width, height);
    }

    public void setActive(boolean on) {
        if (engine != null) engine.setActive(on);
    }

    public void setPaused(boolean paused) {
        if (engine != null) engine.setPaused(paused);
    }

    public void learn(boolean on) {
        if (engine != null) engine.learn(on);
    }

    public void setTyping(boolean on) {
        if (engine != null) engine.setTyping(on);
    }

    public void setLobby(boolean on) {
        if (engine != null) engine.setLobby(on);
    }

    private final Object rotLock = new Object();
    private boolean rotForced;
    private String savedAuto = "1", savedRot = "0";

    /** First line of what a command prints ("" when it fails). */
    private String capture(String... cmd) {
        try {
            Process p = new ProcessBuilder(cmd).redirectErrorStream(true).start();
            java.io.BufferedReader r = new java.io.BufferedReader(new java.io.InputStreamReader(p.getInputStream(), "UTF-8"));
            String line = r.readLine();
            p.waitFor();
            return line == null ? "" : line.trim();
        } catch (Throwable t) {
            return "";
        }
    }

    /** Game-booster style: lock the screen to landscape (rotation 1 or 3) while mapping, or give the old setting back (-1). */
    public void forceRotation(final int rotation) {
        Thread t = new Thread(new Runnable() {
            @Override
            public void run() {
                synchronized (rotLock) {
                    if (rotation == 1 || rotation == 3) {
                        if (!rotForced) {
                            String a = capture("settings", "get", "system", "accelerometer_rotation");
                            String r = capture("settings", "get", "system", "user_rotation");
                            savedAuto = a.matches("[01]") ? a : "1";
                            savedRot = r.matches("[0-3]") ? r : "0";
                            rotForced = true;
                        }
                        capture("settings", "put", "system", "accelerometer_rotation", "0");
                        capture("settings", "put", "system", "user_rotation", String.valueOf(rotation));
                    } else if (rotForced) {
                        capture("settings", "put", "system", "user_rotation", savedRot);
                        capture("settings", "put", "system", "accelerometer_rotation", savedAuto);
                        rotForced = false;
                    }
                }
            }
        }, "kyto-rotation");
        t.setDaemon(true);
        t.start();
    }

    /** One key press (Android key number): music keys, volume, Home, Back, recents. */
    public void pressKey(int androidKey) {
        final Injector i = injector;
        if (i == null || androidKey <= 0 || androidKey > 400) return;
        i.key(androidKey, true);
        i.key(androidKey, false);
    }

    private static final java.util.regex.Pattern PKG = java.util.regex.Pattern.compile("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z0-9_]+)+");

    /** Task manager: stops an app. The name is checked first because it ends up in a shell command. */
    public void forceStop(String pkg) {
        if (pkg != null && pkg.startsWith("kyto:")) {       // a Gamespace command (screenshot, record, do not disturb ...), see GameCmd
            String[] argv = GameCmd.argv(pkg, System.currentTimeMillis());
            if (argv == null) log("refused a strange command");
            else shell(pkg, argv);
            return;
        }
        if (pkg == null || pkg.length() > 200 || !PKG.matcher(pkg).matches()) {
            log("force-stop: refused a strange package name");
            return;
        }
        shell("force-stop " + pkg, "am", "force-stop", pkg);
    }

    /** Android's own "show touches" (the dots where a finger is). */
    public void showTouches(boolean on) {
        shell("show touches " + (on ? "on" : "off"), "settings", "put", "system", "show_touches", on ? "1" : "0");
    }

    private void shell(final String what, final String... cmd) {
        Thread t = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    Process p = new ProcessBuilder(cmd).redirectErrorStream(true).start();
                    java.io.InputStream in = p.getInputStream();
                    byte[] b = new byte[512];
                    int n = in.read(b);
                    int code = p.waitFor();
                    if (code != 0) log(what + " failed (" + code + ")" + (n > 0 ? ": " + new String(b, 0, n, "UTF-8").trim() : ""));
                } catch (Throwable e) {
                    log(what + " failed: " + e);
                }
            }
        }, "kyto-shell");
        t.setDaemon(true);
        t.start();
    }

    public String status() {
        StringBuilder b = new StringBuilder();
        b.append("touch: ");
        if (injector != null) {
            b.append("ok (").append(injector.how).append(")");
            if (injector.failures() > 0) b.append(", ").append(injector.failures()).append(" refused: ").append(injector.lastError);
        } else {
            b.append("NOT available - ").append(injectError);
        }
        b.append('\n');
        b.append("grab: ").append(Native.loaded ? "ok" : "not available (" + Native.error + ")").append('\n');
        b.append("system arrow: ").append(pointerHider != null ? pointerHider.describe() : "not used yet").append('\n');
        b.append("devices:\n").append(devices != null ? devices.summary() : "  -\n");
        if (!lastLog.isEmpty()) b.append("last message: ").append(lastLog).append('\n');
        return b.toString();
    }

    public void testTap(final float x, final float y) {
        final Touch t = touch;
        if (t == null) return;
        Thread th = new Thread(new Runnable() {
            @Override
            public void run() {
                int slot = t.down(x, y);
                try {
                    Thread.sleep(80);
                } catch (InterruptedException ignore) {
                }
                t.up(slot);
            }
        });
        th.setDaemon(true);
        th.start();
    }

    /** The app went away: give the mouse and keyboard back to Android, keep the process for the next connection. */
    public void detach() {
        cb = null;
        if (rotForced) forceRotation(-1);
        try {
            if (engine != null) engine.setActive(false);
        } catch (Throwable ignore) {
        }
    }

    public void destroy() {
        alive = false;
        try {
            if (engine != null) engine.setActive(false);
            if (devices != null) devices.stop();
        } catch (Throwable ignore) {
        }
        System.exit(0);
    }
}
