// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse;

import android.content.ComponentName;
import android.content.Context;
import android.content.ServiceConnection;
import android.content.pm.PackageManager;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.SystemClock;
import android.util.DisplayMetrics;
import android.view.WindowManager;

import org.kyto.mouse.core.Engine;
import org.kyto.mouse.core.Profile;
import org.kyto.mouse.server.KytoUserService;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import rikka.shizuku.Shizuku;

/**
 * The link between the app and the privileged server: the five ways to start it (see the activation dialog), permission, connecting,
 * and every call to it. One per app process.
 */
final class Backend {
    static final String SHIZUKU_PKG = "moe.shizuku.privileged.api";
    static final int REQ = 7001;

    static final String M_SHIZUKU = "shizuku";
    static final String M_LEGACY = "shizuku_legacy";
    static final String M_ROOT = "root";
    static final String M_CABLE = "cable";
    static final String M_WIRELESS = "wireless";

    interface Listener {
        void changed();
    }

    interface CursorListener {
        void cursor(float x, float y, boolean visible);
    }

    interface Learner {
        void learned(int code);
    }

    /** level: 0 cannot work yet, 1 one step left, 2 ready / connected. */
    static final class Info {
        final int level;
        final String text;

        Info(int level, String text) {
            this.level = level;
            this.text = text;
        }
    }

    private static Backend inst;

    static synchronized Backend get(Context c) {
        if (inst == null) inst = new Backend(c.getApplicationContext());
        return inst;
    }

    private final Context ctx;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final List<Listener> listeners = new CopyOnWriteArrayList<Listener>();
    private volatile Link link;
    private volatile boolean busy;
    volatile int mode = Engine.OFF;
    volatile String lastLog = "";
    volatile String serverWho = "";
    volatile int mice, keyboards;
    volatile CursorListener cursorListener;
    volatile Learner learner;
    private volatile String deviceNote = "";
    private long noteAt;
    private boolean noteBusy;

    private Backend(Context c) {
        ctx = c;
        try {
            Shizuku.addBinderReceivedListenerSticky(new Shizuku.OnBinderReceivedListener() {
                @Override
                public void onBinderReceived() {
                    postChanged();
                }
            });
            Shizuku.addBinderDeadListener(new Shizuku.OnBinderDeadListener() {
                @Override
                public void onBinderDead() {
                    if (link instanceof BinderLink) dropLink();
                    postChanged();
                }
            });
            Shizuku.addRequestPermissionResultListener(new Shizuku.OnRequestPermissionResultListener() {
                @Override
                public void onRequestPermissionResult(int requestCode, int grantResult) {
                    postChanged();
                }
            });
        } catch (Throwable ignore) {
        }
    }

    void addListener(Listener l) {
        listeners.add(l);
    }

    void removeListener(Listener l) {
        listeners.remove(l);
    }

    void changed() {
        for (Listener l : listeners) l.changed();
    }

    void postChanged() {
        main.post(new Runnable() {
            @Override
            public void run() {
                changed();
            }
        });
    }

    String method() {
        return Store.get(ctx).method();
    }

    boolean connected() {
        return link != null;
    }

    boolean busy() {
        return busy;
    }

    // ---------------------------------------------------------------- state of Shizuku

    boolean shizukuInstalled() {
        try {
            ctx.getPackageManager().getPackageInfo(SHIZUKU_PKG, 0);
            return true;
        } catch (Throwable e) {
            return false;
        }
    }

    /** 0 not installed, 1 not running, 2 needs permission, 3 ready. */
    int shizukuState() {
        if (!shizukuInstalled()) return 0;
        try {
            if (!Shizuku.pingBinder() || Shizuku.isPreV11()) return 1;
            if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) return 2;
            return 3;
        } catch (Throwable e) {
            return 1;
        }
    }

    void requestPermission() {
        try {
            Shizuku.requestPermission(REQ);
        } catch (Throwable ignore) {
        }
    }

    /** What the activation dialog shows under each method. */
    Info info(String m) {
        if (connected() && m.equals(method())) return new Info(2, T.s("Connected"));
        if (m.equals(M_SHIZUKU) || m.equals(M_LEGACY)) {
            switch (shizukuState()) {
                case 0: return new Info(0, T.s("Shizuku is not installed"));
                case 1: return new Info(0, T.s("Shizuku is installed but not running"));
                case 2: return new Info(1, T.s("Shizuku needs your permission"));
                default: return new Info(2, T.s("Shizuku is ready"));
            }
        }
        if (m.equals(M_ROOT)) return new Info(1, T.s("Root permission is asked when you press Start"));
        if (m.equals(M_CABLE)) return new Info(1, T.s("Needs a one-time step from a computer"));
        return new Info(0, T.s("Not available in this version"));
    }

    // ---------------------------------------------------------------- events from the server (any thread)

    void evCursor(final float x, final float y, final boolean visible) {
        final CursorListener l = cursorListener;
        if (l == null) return;
        main.post(new Runnable() {
            @Override
            public void run() {
                l.cursor(x, y, visible);
            }
        });
    }

    void evMode(int m) {
        mode = m;
        postChanged();
    }

    void evLearned(final int code) {
        main.post(new Runnable() {
            @Override
            public void run() {
                Learner l = learner;
                if (l != null) l.learned(code);
            }
        });
    }

    void evDevices(int m, int k) {
        mice = m;
        keyboards = k;
        postChanged();
    }

    void evLog(String line) {
        lastLog = line;
        postChanged();
    }

    void linkLost(Link l) {
        if (link == l) {
            link = null;
            mode = Engine.OFF;
            mice = 0;
            keyboards = 0;
            lastLog = T.s("The connection to the server was lost");
            postChanged();
        }
    }

    private void dropLink() {
        Link l = link;
        link = null;
        mode = Engine.OFF;
        mice = 0;
        keyboards = 0;
        if (l != null) l.close();
    }

    // ---------------------------------------------------------------- Shizuku user service (method "Shizuku")

    private final org.kyto.mouse.IKytoCallback.Stub callback = new org.kyto.mouse.IKytoCallback.Stub() {
        @Override
        public void onCursor(float x, float y, boolean visible) {
            evCursor(x, y, visible);
        }

        @Override
        public void onMode(int m) {
            evMode(m);
        }

        @Override
        public void onLearned(int code) {
            evLearned(code);
        }

        @Override
        public void onLog(String line) {
            evLog(line);
        }

        @Override
        public void onDevices(int m, int k) {
            evDevices(m, k);
        }
    };

    private static final class BinderLink implements Link {
        final org.kyto.mouse.IKytoService s;

        BinderLink(org.kyto.mouse.IKytoService s) {
            this.s = s;
        }

        @Override
        public void setProfile(String json) {
            try {
                s.setProfile(json);
            } catch (Throwable ignore) {
            }
        }

        @Override
        public void setScreen(int w, int h) {
            try {
                s.setScreen(w, h);
            } catch (Throwable ignore) {
            }
        }

        @Override
        public void setActive(boolean on) {
            try {
                s.setActive(on);
            } catch (Throwable ignore) {
            }
        }

        @Override
        public void setPaused(boolean paused) {
            try {
                s.setPaused(paused);
            } catch (Throwable ignore) {
            }
        }

        @Override
        public void learn(boolean on) {
            try {
                s.learn(on);
            } catch (Throwable ignore) {
            }
        }

        @Override
        public void testTap(float x, float y) {
            try {
                s.testTap(x, y);
            } catch (Throwable ignore) {
            }
        }

        @Override
        public void setTyping(boolean on) {
            try {
                s.setTyping(on);
            } catch (Throwable ignore) {
            }
        }

        @Override
        public void setLobby(boolean on) {
            try {
                s.setLobby(on);
            } catch (Throwable ignore) {
            }
        }

        @Override
        public void forceRotation(int rotation) {
            try {
                s.forceRotation(rotation);
            } catch (Throwable ignore) {
            }
        }

        @Override
        public void forceStop(String pkg) {
            try {
                s.forceStop(pkg);
            } catch (Throwable ignore) {
            }
        }

        @Override
        public void showTouches(boolean on) {
            try {
                s.showTouches(on);
            } catch (Throwable ignore) {
            }
        }

        @Override
        public void pressKey(int androidKey) {
            try {
                s.pressKey(androidKey);
            } catch (Throwable ignore) {
            }
        }

        @Override
        public String status() {
            try {
                return s.status();
            } catch (Throwable t) {
                return "status failed: " + t;
            }
        }

        @Override
        public void quit() {
            try {
                s.destroy();
            } catch (Throwable ignore) {
            }
        }

        @Override
        public void close() {
        }
    }

    private boolean binding;

    private final ServiceConnection conn = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder binder) {
            org.kyto.mouse.IKytoService s = org.kyto.mouse.IKytoService.Stub.asInterface(binder);
            binding = false;
            try {
                int[] sz = realSize(ctx);
                s.init(nativeLib(), sz[0], sz[1], callback);
                s.setProfile(Store.get(ctx).cur().toJson());
                link = new BinderLink(s);
            } catch (Throwable t) {
                lastLog = "init failed: " + t;
                link = null;
            }
            postChanged();
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            binding = false;
            if (link instanceof BinderLink) {
                link = null;
                mode = Engine.OFF;
            }
            postChanged();
        }
    };

    @SuppressWarnings("deprecation")
    private int versionCode() {
        try {
            return ctx.getPackageManager().getPackageInfo(ctx.getPackageName(), 0).versionCode;
        } catch (Throwable e) {
            return 1;
        }
    }

    private String nativeLib() {
        File lib = new File(ctx.getApplicationInfo().nativeLibraryDir, "libkytograb.so");
        return lib.exists() ? lib.getAbsolutePath() : "";
    }

    private void bindShizuku() {
        if (link != null || binding || shizukuState() != 3) return;
        binding = true;
        try {
            Shizuku.UserServiceArgs args = new Shizuku.UserServiceArgs(new ComponentName(ctx.getPackageName(), KytoUserService.class.getName()))
                    .daemon(false)
                    .processNameSuffix("service")
                    .debuggable(false)
                    .version(versionCode());
            Shizuku.bindUserService(args, conn);
        } catch (Throwable t) {
            binding = false;
            lastLog = "bind failed: " + t;
        }
    }

    // ---------------------------------------------------------------- the stand-alone server (root, cable, Shizuku legacy)

    /** The shell line that starts the server in its own process. */
    String startLine() {
        String apk = ctx.getApplicationInfo().sourceDir;
        int uid = ctx.getApplicationInfo().uid;
        return "nohup /system/bin/app_process -Djava.class.path=" + apk + " /system/bin --nice-name=kyto_server org.kyto.mouse.server.Main " + uid
                + " >/data/local/tmp/kyto_server.log 2>&1 &";
    }

    /** Writes start.sh where "adb shell" can run it. Returns the path as the computer sees it, or null. */
    String writeScript() {
        try {
            File dir = ctx.getExternalFilesDir(null);
            if (dir == null) return null;
            File f = new File(dir, "start.sh");
            String sh = "#!/system/bin/sh\n# Kyto Mouse Pro: starts the server. Run: sh start.sh\n"
                    + startLine() + "\nsleep 1\necho \"Kyto Mouse Pro server started. You can unplug the cable now.\"\n";
            FileOutputStream o = new FileOutputStream(f);
            o.write(sh.getBytes("UTF-8"));
            o.close();
            return "/sdcard/Android/data/" + ctx.getPackageName() + "/files/start.sh";
        } catch (Throwable t) {
            lastLog = "cannot write start.sh: " + t;
            return null;
        }
    }

    String adbCommand() {
        String p = writeScript();
        return "adb shell sh " + (p != null ? p : "/sdcard/Android/data/" + ctx.getPackageName() + "/files/start.sh");
    }

    private static String drain(InputStream in) {
        try {
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            byte[] buf = new byte[1024];
            int n;
            while ((n = in.read(buf)) > 0 && b.size() < 4000) b.write(buf, 0, n);
            return b.toString("UTF-8").trim();
        } catch (Throwable t) {
            return "";
        }
    }

    /** Returns null when the start command ran, otherwise what went wrong. */
    private String runStart(String m) {
        String line = startLine();
        if (m.equals(M_ROOT)) {
            try {
                Process p = Runtime.getRuntime().exec(new String[]{"su", "-c", line});
                int code = p.waitFor();
                if (code != 0) return T.s("Root was refused or is not available") + " (" + drain(p.getErrorStream()) + ")";
                return null;
            } catch (Throwable t) {
                return T.s("Root was refused or is not available") + " (" + t.getMessage() + ")";
            }
        }
        if (m.equals(M_LEGACY)) {
            if (shizukuState() != 3) return T.s("Shizuku is not ready");
            try {
                Method nm = Shizuku.class.getDeclaredMethod("newProcess", String[].class, String[].class, String.class);
                nm.setAccessible(true);
                Process p = (Process) nm.invoke(null, new Object[]{new String[]{"sh", "-c", line}, null, null});
                int code = p.waitFor();
                if (code != 0) return "Shizuku shell: exit " + code + " " + drain(p.getErrorStream());
                return null;
            } catch (Throwable t) {
                Throwable c = t.getCause() != null ? t.getCause() : t;
                return "Shizuku legacy: " + c;
            }
        }
        if (m.equals(M_CABLE)) return T.s("The server is not running. Start it from a computer first (see the steps).");
        return T.s("Not available in this version");
    }

    /** Connects to a running stand-alone server; starts one first when the method can do that itself. Does not block. */
    private void connectSocket(final boolean startIfDown) {
        if (busy || link != null) return;
        busy = true;
        postChanged();
        final String m = method();
        Thread t = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    SocketLink l = SocketLink.connect(Backend.this);
                    if (l == null && startIfDown) {
                        String err = runStart(m);
                        if (err != null) {
                            lastLog = err;
                        } else {
                            for (int i = 0; i < 40 && l == null; i++) {
                                try {
                                    Thread.sleep(250);
                                } catch (InterruptedException e) {
                                    break;
                                }
                                l = SocketLink.connect(Backend.this);
                            }
                            if (l == null) lastLog = T.s("The server did not come up. See Diagnostics.");
                        }
                    } else if (l == null) {
                        lastLog = T.s("No server found. Start it first.");
                    }
                    if (l != null) {
                        int[] sz = realSize(ctx);
                        l.init(nativeLib(), sz[0], sz[1]);
                        l.setProfile(Store.get(ctx).cur().toJson());
                        link = l;
                        lastLog = "";
                    }
                } catch (Throwable e) {
                    lastLog = "connect: " + e;
                } finally {
                    busy = false;
                    postChanged();
                }
            }
        }, "kyto-connect");
        t.setDaemon(true);
        t.start();
    }

    // ---------------------------------------------------------------- start / stop

    /** Starts the chosen method, or just reconnects. Does not block: watch connected() / Listener. */
    void activate() {
        if (link != null) return;
        String m = method();
        if (m.equals(M_SHIZUKU)) {
            bindShizuku();
        } else if (m.equals(M_WIRELESS)) {
            lastLog = T.s("Not available in this version");
            postChanged();
        } else {
            connectSocket(true);
        }
    }

    /** Looks for a server that is already running, never starts one. */
    void reconnect() {
        if (link != null) return;
        String m = method();
        if (m.equals(M_SHIZUKU)) bindShizuku();
        else if (!m.equals(M_WIRELESS)) connectSocket(false);
    }

    /** Switch the method: lets go of the old connection (a stand-alone server keeps running). */
    void useMethod(String m) {
        if (!m.equals(method())) {
            dropLink();
            Store.get(ctx).setMethod(m);
        }
        postChanged();
    }

    /** Shuts the server process down. */
    void stopServer() {
        Link l = link;
        link = null;
        mode = Engine.OFF;
        if (l != null) l.quit();
        postChanged();
    }

    // ---------------------------------------------------------------- calls (never throw)

    void setProfile(Profile p) {
        Link l = link;
        if (l != null) l.setProfile(p.toJson());
    }

    void setScreen(int w, int h) {
        Link l = link;
        if (l != null) l.setScreen(w, h);
    }

    void setActive(boolean on) {
        Link l = link;
        if (l == null) return;
        l.setActive(on);
        if (!on) mode = Engine.OFF;
    }

    void setPaused(boolean paused) {
        Link l = link;
        if (l != null) l.setPaused(paused);
    }

    void learn(boolean on) {
        Link l = link;
        if (l != null) l.learn(on);
    }

    void testTap(float x, float y) {
        Link l = link;
        if (l != null) l.testTap(x, y);
    }

    void setTyping(boolean on) {
        Link l = link;
        if (l != null) l.setTyping(on);
    }

    void setLobby(boolean on) {
        Link l = link;
        if (l != null) l.setLobby(on);
    }

    void forceRotation(int rotation) {
        Link l = link;
        if (l != null) l.forceRotation(rotation);
    }

    void forceStop(String pkg) {
        Link l = link;
        if (l != null) l.forceStop(pkg);
    }

    /** True while this app has switched Android's "show touches" on (it is switched off again when the mapping stops). */
    volatile boolean touchesOn;

    void showTouches(boolean on) {
        Link l = link;
        if (l == null) return;
        l.showTouches(on);
        touchesOn = on;
    }

    /** One key press by the server (Android key number). False when there is no server. */
    boolean pressKey(int androidKey) {
        Link l = link;
        if (l == null) return false;
        l.pressKey(androidKey);
        return true;
    }

    /**
     * Why the server cannot use the mouse / keyboard that Android sees: the problem lines of its device list ("cannot open /dev/input/event5: EACCES" ...).
     * It asks the server in the background (at most every 5 seconds) and tells the screen when the answer changed.
     */
    String deviceNote() {
        long now = SystemClock.uptimeMillis();
        boolean go;
        synchronized (this) {
            go = link != null && !noteBusy && now - noteAt > 5000;
            if (go) {
                noteBusy = true;
                noteAt = now;
            }
        }
        if (go) {
            Thread t = new Thread(new Runnable() {
                @Override
                public void run() {
                    String n = "";
                    try {
                        n = noteFrom(status());
                    } catch (Throwable ignore) {
                    }
                    boolean changed = !n.equals(deviceNote);
                    deviceNote = n;
                    synchronized (Backend.this) {
                        noteBusy = false;
                    }
                    if (changed) postChanged();
                }
            }, "kyto-note");
            t.setDaemon(true);
            t.start();
        }
        return deviceNote;
    }

    /** The lines between "devices:" and the next unindented line, at most three, short. */
    static String noteFrom(String st) {
        if (st == null) return "";
        int a = st.indexOf("devices:\n");
        if (a < 0) return "";
        StringBuilder b = new StringBuilder();
        int n = 0;
        for (String line : st.substring(a + 9).split("\n")) {
            if (!line.startsWith("  ")) break;
            String t = line.trim();
            if (t.isEmpty() || t.startsWith("reading")) continue;
            if (n++ >= 3) break;
            if (b.length() > 0) b.append('\n');
            b.append(t.length() > 140 ? t.substring(0, 140) : t);
        }
        return b.toString();
    }

    /** Blocks for a moment: call from a thread, not from the screen thread. */
    String status() {
        Link l = link;
        if (l == null) return T.s("The server is not running.");
        return l.status();
    }

    // ---------------------------------------------------------------- screen

    @SuppressWarnings("deprecation")
    static int[] realSize(Context c) {
        DisplayMetrics dm = new DisplayMetrics();
        WindowManager wm = (WindowManager) c.getSystemService(Context.WINDOW_SERVICE);
        wm.getDefaultDisplay().getRealMetrics(dm);
        return new int[]{dm.widthPixels, dm.heightPixels};
    }
}
