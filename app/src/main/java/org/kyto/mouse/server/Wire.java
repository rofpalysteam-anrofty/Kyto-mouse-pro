// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse.server;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * The little language between the app and a server that was started without Shizuku's binder (root, adb from a PC, "Shizuku legacy").
 * Every message is: one byte (what), then its fields. Strings are an int length + UTF-8 bytes.
 */
public final class Wire {
    public static final String SOCKET = "kyto_mouse_server";   // abstract local socket
    public static final int PROTOCOL = 3;

    // app -> server
    public static final int HELLO = 1;       // int protocol
    public static final int INIT = 2;        // string nativeLib, int w, int h
    public static final int PROFILE = 3;     // string json
    public static final int SCREEN = 4;      // int w, int h
    public static final int ACTIVE = 5;      // boolean
    public static final int PAUSED = 6;      // boolean
    public static final int LEARN = 7;       // boolean
    public static final int TESTTAP = 8;     // float x, float y
    public static final int STATUS = 9;      //
    public static final int QUIT = 10;       //
    public static final int TYPING = 11;     // boolean
    public static final int FORCESTOP = 12;  // string package
    public static final int SHOWTOUCH = 13;  // boolean
    public static final int PRESSKEY = 14;   // int android key
    public static final int LOBBY = 15;      // boolean (true: lobby, false: match)
    public static final int ROTATION = 23;   // int (1 or 3: force landscape, -1: give the old setting back)  [app -> server]

    // server -> app
    public static final int HELLO_OK = 16;   // int protocol, string who (uid)
    public static final int CURSOR = 17;     // float x, float y, boolean visible
    public static final int MODE = 18;       // int
    public static final int LEARNED = 19;    // int
    public static final int LOG = 20;        // string
    public static final int STATUS_TEXT = 21;// string
    public static final int DEVICES = 22;    // int mice, int keyboards

    private static final int MAX = 4 * 1024 * 1024;

    private Wire() {
    }

    public static void writeString(DataOutputStream o, String s) throws IOException {
        byte[] b = (s == null ? "" : s).getBytes("UTF-8");
        o.writeInt(b.length);
        o.write(b);
    }

    public static String readString(DataInputStream in) throws IOException {
        int n = in.readInt();
        if (n < 0 || n > MAX) throw new IOException("bad length " + n);
        byte[] b = new byte[n];
        in.readFully(b);
        return new String(b, "UTF-8");
    }
}
