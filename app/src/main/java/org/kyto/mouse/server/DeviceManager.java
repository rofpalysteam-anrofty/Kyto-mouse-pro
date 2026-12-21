// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse.server;

import android.os.SystemClock;

import org.kyto.mouse.core.DeviceList;
import org.kyto.mouse.core.Engine;
import org.kyto.mouse.core.EvdevParser;
import org.kyto.mouse.core.InputRouter;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Finds the USB / Bluetooth keyboards and mice, reads their events (one thread each) and can "grab" them, so that Android does not see them
 * while the mapping is on. New devices are found every second. The list comes from /proc/bus/input/devices when the helper may read it;
 * on many phones it may not (EACCES), then from `getevent -p`, and when that does not work either, by asking each /dev/input/eventN
 * directly (native `info`). The two last ways only run again when the folder /dev/input changes.
 *
 * A device is only counted once it was really opened. When it cannot be opened (no permission ...) the reason is kept for the diagnostics
 * and the device is tried again every few seconds, without telling the app again and again.
 */
final class DeviceManager {
    private static final long RETRY_MS = 4000;

    private final Engine engine;
    private final Runnable onChange;
    private Runnable onGrabChange;
    private final boolean is64 = android.os.Process.is64Bit();
    private final Map<String, Reader> readers = new HashMap<String, Reader>();
    private volatile boolean alive = true;
    private boolean grabOn, grabMouse = true, grabKeys = true;
    private String lastError = "";
    private String seen = "";
    private String via = "";                       // how the device list was made, for the diagnostics
    private String procProblem = "";
    private String listKey = null;                 // what /dev/input looked like when the list below was made
    private List<DeviceList.Dev> listed = new ArrayList<DeviceList.Dev>();
    private long listTried;
    private int lastMice = -1, lastKeys = -1;

    DeviceManager(Engine engine, Runnable onChange) {
        this.engine = engine;
        this.onChange = onChange;
    }

    synchronized int mice() {
        int n = 0;
        for (Reader r : readers.values()) if (r.open && r.dev.mouse) n++;
        return n;
    }

    synchronized int keyboards() {
        int n = 0;
        for (Reader r : readers.values()) if (r.open && !r.dev.mouse && r.dev.letters) n++;
        return n;
    }

    /** Tells the app, but only when the numbers changed. */
    private void changed() {
        int m, k;
        synchronized (this) {
            m = mice();
            k = keyboards();
            if (m == lastMice && k == lastKeys) return;
            lastMice = m;
            lastKeys = k;
        }
        try {
            if (onChange != null) onChange.run();
        } catch (Throwable ignore) {
        }
    }

    void setOnGrabChange(Runnable r) {
        onGrabChange = r;
    }

    private void grabChanged() {
        Runnable r = onGrabChange;
        if (r == null) return;
        try {
            r.run();
        } catch (Throwable ignore) {
        }
    }

    /** Is a mouse taken away from Android right now? */
    synchronized boolean mouseGrabbed() {
        for (Reader r : readers.values()) if (r.open && r.grabbed && r.dev.mouse) return true;
        return false;
    }

    /** The app (re)connected: it has not heard the numbers yet. */
    synchronized void forget() {
        lastMice = -1;
        lastKeys = -1;
    }

    void start() {
        Thread t = new Thread(new Runnable() {
            @Override
            public void run() {
                while (alive) {
                    try {
                        scan();
                    } catch (Throwable e) {
                        lastError = String.valueOf(e);
                    }
                    try {
                        Thread.sleep(1000);
                    } catch (InterruptedException e) {
                        return;
                    }
                }
            }
        }, "kyto-devices");
        t.setDaemon(true);
        t.start();
    }

    void stop() {
        alive = false;
        synchronized (this) {
            for (Reader r : readers.values()) r.finish();
        }
    }

    private static String readAll(String path) throws Exception {
        InputStream in = new FileInputStream(path);
        try {
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] b = new byte[4096];
            int n;
            while ((n = in.read(b)) > 0) bo.write(b, 0, n);
            return bo.toString("UTF-8");
        } finally {
            in.close();
        }
    }

    /** Runs `getevent -p` (at most a few seconds) and returns what it printed, or "" when it cannot be run. */
    private static String getevent() {
        Process p = null;
        try {
            p = new ProcessBuilder("/system/bin/getevent", "-p").redirectErrorStream(true).start();
            final InputStream in = p.getInputStream();
            final ByteArrayOutputStream bo = new ByteArrayOutputStream();
            Thread t = new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        byte[] b = new byte[4096];
                        int n;
                        while ((n = in.read(b)) > 0) bo.write(b, 0, n);
                    } catch (Throwable ignore) {
                    }
                }
            }, "kyto-getevent");
            t.setDaemon(true);
            t.start();
            if (!p.waitFor(4, TimeUnit.SECONDS)) return "";
            t.join(500);
            return bo.toString("UTF-8");
        } catch (Throwable e) {
            return "";
        } finally {
            if (p != null) p.destroy();
        }
    }

    /** The devices, however they can be found (see the class comment). Never throws. */
    private List<DeviceList.Dev> discover() {
        try {
            List<DeviceList.Dev> devs = DeviceList.parse(readAll("/proc/bus/input/devices"));
            via = "/proc/bus/input/devices";
            procProblem = "";
            return devs;
        } catch (Throwable e) {
            procProblem = String.valueOf(e);
        }
        long now = SystemClock.uptimeMillis();
        String[] names = new File("/dev/input").list();
        String key;
        if (names == null) {
            key = "?" + (now / 3000);                  // the folder cannot be listed: ask again every few seconds
        } else {
            Arrays.sort(names);
            StringBuilder b = new StringBuilder();
            for (String n : names) b.append(n).append(',');
            key = b.toString();
        }
        if (key.equals(listKey)) return listed;
        if (listKey == null && now - listTried < 3000 && listTried != 0) return listed;     // nothing found last time: not every second
        listTried = now;
        List<DeviceList.Dev> out = DeviceList.parseGetevent(getevent());
        String how = "getevent";
        if (out.isEmpty() && names != null && Native.loaded) {
            how = "/dev/input";
            for (String n : names) {
                if (!n.matches("event\\d+")) continue;
                DeviceList.Dev d = DeviceList.fromProbe(n, Native.info("/dev/input/" + n));
                if (d != null) out.add(d);
            }
        }
        if (out.isEmpty()) {
            via = "nothing (/proc: " + procProblem + "; getevent and /dev/input gave no devices)";
            listKey = null;
        } else {
            via = how;
            listKey = key;
        }
        listed = out;
        return out;
    }

    private void scan() throws Exception {
        List<DeviceList.Dev> devs = discover();
        lastError = "";
        long now = SystemClock.uptimeMillis();
        StringBuilder ignored = new StringBuilder();
        List<String> present = new ArrayList<String>();
        synchronized (this) {
            for (DeviceList.Dev d : devs) {
                if (!d.wanted()) {
                    if (d.event != null && ignored.length() < 600) ignored.append("  ignored: ").append(d.describe()).append('\n');
                    continue;
                }
                present.add(d.id());
                Reader old = readers.get(d.id());
                if (old != null) {
                    if (!old.ended || now - old.endedAt < RETRY_MS) continue;     // still reading, or failed a moment ago
                    readers.remove(d.id());
                }
                Reader r = new Reader(d);
                readers.put(d.id(), r);
                r.start();
            }
            // devices that were unplugged
            List<String> gone = new ArrayList<String>();
            for (String id : readers.keySet()) if (!present.contains(id)) gone.add(id);
            for (String id : gone) {
                Reader r = readers.remove(id);
                if (r != null) r.finish();
            }
            seen = ignored.toString();
        }
        changed();
    }

    synchronized void setGrab(boolean on, boolean mouse, boolean keys) {
        grabOn = on;
        grabMouse = mouse;
        grabKeys = keys;
        for (Reader r : readers.values()) r.applyGrab();
    }

    static String errnoName(int e) {
        switch (e) {
            case 1: return "EPERM";
            case 2: return "ENOENT";
            case 13: return "EACCES";
            case 19: return "ENODEV";
            case 24: return "EMFILE";
            default: return "errno " + e;
        }
    }

    synchronized String summary() {
        StringBuilder b = new StringBuilder();
        for (Reader r : readers.values()) {
            b.append("  ").append(r.dev.describe()).append(": ");
            if (r.open) b.append(r.grabbed ? "reading, grabbed" : (r.wantsGrab() ? "reading, NOT grabbed" : "reading"));
            else if (!r.problem.isEmpty()) b.append(r.problem);
            else b.append("opening ...");
            b.append('\n');
        }
        if (readers.isEmpty()) b.append("  (no USB / Bluetooth mouse or keyboard found; device list: ").append(via.isEmpty() ? "not made yet" : via).append(")\n");
        b.append(seen);
        if (!lastError.isEmpty()) b.append("  device scan error: ").append(lastError).append('\n');
        return b.toString();
    }

    private final class Reader extends Thread {
        final DeviceList.Dev dev;
        volatile boolean running = true;
        volatile boolean open, ended;
        volatile long endedAt;
        volatile String problem = "";
        int fd = -1;
        FileInputStream fis;
        boolean grabbed;

        Reader(DeviceList.Dev dev) {
            super("kyto-" + dev.event);
            this.dev = dev;
            setDaemon(true);
        }

        boolean wantsGrab() {
            return grabOn && ((dev.mouse && grabMouse) || (!dev.mouse && dev.letters && grabKeys));
        }

        void finish() {
            running = false;
        }

        /** Called with the manager locked. */
        void applyGrab() {
            if (!Native.loaded || fd < 0) return;
            boolean want = wantsGrab();
            if (want == grabbed) return;
            if (Native.grab(fd, want) == 0) grabbed = want;
            else problem = "cannot " + (want ? "grab" : "release") + " the device";
            grabChanged();
        }

        @Override
        public void run() {
            try {
                if (Native.loaded) {
                    int f = Native.open(dev.path());
                    if (f < 0) {
                        problem = "cannot open " + dev.path() + ": " + errnoName(-f);
                        return;
                    }
                    fd = f;
                } else {
                    fis = new FileInputStream(dev.path());
                }
                open = true;
                synchronized (DeviceManager.this) {
                    applyGrab();
                }
                changed();
                EvdevParser parser = new EvdevParser(is64);
                InputRouter router = new InputRouter(engine);
                byte[] buf = new byte[384];
                while (running && alive) {
                    int n;
                    if (fd >= 0) {
                        n = Native.read(fd, buf, 400);
                        if (n == -2) continue;
                    } else {
                        n = fis.read(buf);
                    }
                    if (n <= 0) {
                        if (running) problem = "the device stopped sending";
                        break;
                    }
                    parser.feed(buf, n, router);
                }
            } catch (Throwable t) {
                problem = "cannot open " + dev.path() + ": " + t.getMessage();
                lastError = dev.event + ": " + t;
            } finally {
                open = false;
                if (fd >= 0) {
                    if (grabbed) Native.grab(fd, false);
                    Native.close(fd);
                    fd = -1;
                }
                boolean was = grabbed;
                grabbed = false;
                if (was) grabChanged();
                if (fis != null) {
                    try {
                        fis.close();
                    } catch (Throwable ignore) {
                    }
                }
                endedAt = SystemClock.uptimeMillis();
                ended = true;
                changed();
            }
        }
    }
}
