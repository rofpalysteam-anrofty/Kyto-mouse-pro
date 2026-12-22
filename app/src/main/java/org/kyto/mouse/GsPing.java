// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;

/**
 * The ping meter: every few seconds a short TCP connection to a public server (1.1.1.1, port 443) is opened and closed again, and the time
 * it took is the number. Nothing is sent; the connection is closed as soon as it is made. It runs only while the person has switched it on
 * and stops with the app (it is off again after the app was closed).
 */
final class GsPing {
    /** Milliseconds of the last try; -1 when there is none (not running, or no answer). */
    static volatile int ms = -1;
    private static Thread thread;

    private GsPing() {
    }

    static synchronized boolean running() {
        return thread != null;
    }

    private static synchronized boolean mine() {
        return thread == Thread.currentThread();
    }

    static synchronized void set(boolean on) {
        if (on) {
            if (thread != null) return;
            thread = new Thread(new Runnable() {
                @Override
                public void run() {
                    loop();
                }
            }, "kyto-ping");
            thread.setDaemon(true);
            thread.start();
        } else {
            Thread t = thread;
            thread = null;
            ms = -1;
            if (t != null) t.interrupt();
        }
    }

    private static void loop() {
        while (mine()) {
            int v = -1;
            Socket s = new Socket();
            try {
                long t0 = System.nanoTime();
                s.connect(new InetSocketAddress(InetAddress.getByAddress(new byte[]{1, 1, 1, 1}), 443), 1500);
                v = (int) ((System.nanoTime() - t0) / 1000000L);
            } catch (Throwable ignore) {
                v = -1;
            } finally {
                try {
                    s.close();
                } catch (Throwable ignore) {
                }
            }
            if (mine()) ms = v;
            try {
                Thread.sleep(2500);
            } catch (InterruptedException e) {
                return;
            }
        }
    }
}
