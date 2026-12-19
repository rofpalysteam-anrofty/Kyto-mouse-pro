// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse.server;

/**
 * Entry point of the stand-alone server (root, adb from a PC, Shizuku legacy):
 * app_process -Djava.class.path=base.apk /system/bin org.kyto.mouse.server.Main APP_UID
 */
public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        int uid;
        try {
            uid = Integer.parseInt(args[0]);
        } catch (Throwable t) {
            System.err.println("usage: Main APP_UID");
            System.exit(2);
            return;
        }
        SocketHost host;
        try {
            host = new SocketHost(new KytoCore(), uid);
        } catch (Throwable t) {
            System.err.println("Kyto server: already running or cannot start: " + t);
            System.exit(3);
            return;
        }
        System.out.println("Kyto server is running (uid " + android.os.Process.myUid() + ", for app uid " + uid + ")");
        host.serve();
    }
}
