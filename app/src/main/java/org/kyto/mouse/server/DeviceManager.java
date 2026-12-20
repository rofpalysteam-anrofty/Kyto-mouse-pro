// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse.server;

import org.kyto.mouse.core.DeviceList;
import org.kyto.mouse.core.Engine;
import org.kyto.mouse.core.EvdevParser;
import org.kyto.mouse.core.InputRouter;

import java.io.ByteArrayOutputStream;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Finds the USB / Bluetooth keyboards and mice, reads their events (one thread each) and can "grab" them, so that Android does not see them
 * while the mapping is on. New devices are found by looking at /proc/bus/input/devices every second and a half.
 */
final class DeviceManager {
    private final Engine engine;
    private final Runnable onChange;
    private final boolean is64 = android.os.Process.is64Bit();
    private final Map<String, Reader> readers = new HashMap<String, Reader>();
    private volatile boolean alive = true;
    private boolean grabOn, grabMouse = true, grabKeys = true;
    private String lastError = "";

    DeviceManager(Engine engine, Runnable onChange) {
        this.engine = engine;
        this.onChange = onChange;
    }

    synchronized int mice() {
        int n = 0;
        for (Reader r : readers.values()) if (r.dev.mouse) n++;
        return n;
    }

    synchronized int keyboards() {
        int n = 0;
        for (Reader r : readers.values()) if (!r.dev.mouse && r.dev.letters) n++;
        return n;
    }

    private void changed() {
        try {
            if (onChange != null) onChange.run();
        } catch (Throwable ignore) {
        }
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
                        Thread.sleep(1500);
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

    private void scan() throws Exception {
        List<DeviceList.Dev> devs = DeviceList.parse(readAll("/proc/bus/input/devices"));
        boolean added = false;
        synchronized (this) {
            for (DeviceList.Dev d : devs) {
                if (!d.wanted() || readers.containsKey(d.id())) continue;
                Reader r = new Reader(d);
                readers.put(d.id(), r);
                r.start();
                added = true;
            }
        }
        if (added) changed();
    }

    synchronized void setGrab(boolean on, boolean mouse, boolean keys) {
        grabOn = on;
        grabMouse = mouse;
        grabKeys = keys;
        for (Reader r : readers.values()) r.applyGrab();
    }

    synchronized String summary() {
        StringBuilder b = new StringBuilder();
        for (Reader r : readers.values()) {
            b.append("  ").append(r.dev.name).append(" (").append(r.dev.kind()).append(", ").append(r.dev.event);
            b.append(r.grabbed ? ", grabbed" : (r.mode() ? ", not grabbed" : "")).append(")\n");
        }
        if (readers.isEmpty()) b.append("  (no USB / Bluetooth mouse or keyboard found)\n");
        if (!lastError.isEmpty()) b.append("  device scan error: ").append(lastError).append('\n');
        return b.toString();
    }

    private final class Reader extends Thread {
        final DeviceList.Dev dev;
        volatile boolean running = true;
        int fd = -1;
        FileInputStream fis;
        boolean grabbed;

        Reader(DeviceList.Dev dev) {
            super("kyto-" + dev.event);
            this.dev = dev;
            setDaemon(true);
        }

        boolean mode() {
            return dev.mouse || dev.letters;
        }

        void finish() {
            running = false;
        }

        /** Called with the manager locked. */
        void applyGrab() {
            if (!Native.loaded || fd < 0) return;
            boolean want = grabOn && ((dev.mouse && grabMouse) || (!dev.mouse && dev.letters && grabKeys));
            if (want == grabbed) return;
            if (Native.grab(fd, want) == 0) grabbed = want;
        }

        @Override
        public void run() {
            try {
                if (Native.loaded) {
                    fd = Native.open(dev.path());
                    if (fd < 0) return;
                    synchronized (DeviceManager.this) {
                        applyGrab();
                    }
                } else {
                    fis = new FileInputStream(dev.path());
                }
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
                    if (n <= 0) break;
                    parser.feed(buf, n, router);
                }
            } catch (Throwable t) {
                lastError = dev.event + ": " + t;
            } finally {
                if (fd >= 0) {
                    if (grabbed) Native.grab(fd, false);
                    Native.close(fd);
                }
                if (fis != null) {
                    try {
                        fis.close();
                    } catch (Throwable ignore) {
                    }
                }
                synchronized (DeviceManager.this) {
                    readers.remove(dev.id());
                }
                changed();
            }
        }
    }
}
