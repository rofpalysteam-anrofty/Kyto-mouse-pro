// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse.server;

/** The functions of native/kytograb.c. When the library cannot be loaded, `loaded` stays false and the app works without "grab". */
final class Native {
    static boolean loaded;
    static String error = "not tried";

    private Native() {
    }

    static void load(String path) {
        if (path == null || path.isEmpty()) {
            error = "no library path";
            return;
        }
        try {
            System.load(path);
            loaded = true;
            error = "";
        } catch (Throwable t) {
            loaded = false;
            error = String.valueOf(t);
        }
    }

    static native int open(String path);

    static native int read(int fd, byte[] buf, int ms);

    static native int grab(int fd, boolean on);

    static native void close(int fd);

    /** "bus|rel|key|name" of one /dev/input/eventN (hex numbers), or "!errno" when it cannot be opened. */
    static native String info(String path);
}
