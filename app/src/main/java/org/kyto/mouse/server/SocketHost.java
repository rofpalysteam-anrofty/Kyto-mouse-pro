// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse.server;

import android.net.Credentials;
import android.net.LocalServerSocket;
import android.net.LocalSocket;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * Lets the app talk to a KytoCore that runs in a stand-alone process. Only the app's own uid is let in (the socket is open to every
 * app on the phone, the check is on who is really on the other end).
 */
final class SocketHost {
    private final KytoCore core;
    private final int appUid;
    private final LocalServerSocket server;

    SocketHost(KytoCore core, int appUid) throws IOException {
        this.core = core;
        this.appUid = appUid;
        this.server = new LocalServerSocket(Wire.SOCKET);   // throws if another server is already running
    }

    /** One client at a time. Never returns. */
    void serve() {
        while (true) {
            LocalSocket s;
            try {
                s = server.accept();
            } catch (IOException e) {
                try {
                    Thread.sleep(200);
                } catch (InterruptedException ie) {
                    return;
                }
                continue;
            }
            try {
                Credentials cr = s.getPeerCredentials();
                if (cr.getUid() != appUid) {
                    s.close();
                    continue;
                }
                handle(s);
            } catch (Throwable t) {
                // client gone
            } finally {
                core.detach();
                try {
                    s.close();
                } catch (IOException ignore) {
                }
            }
        }
    }

    private void handle(LocalSocket s) throws IOException {
        final DataInputStream in = new DataInputStream(new BufferedInputStream(s.getInputStream()));
        final DataOutputStream out = new DataOutputStream(new BufferedOutputStream(s.getOutputStream()));

        final KytoCore.Events ev = new KytoCore.Events() {
            @Override
            public void cursor(float x, float y, boolean visible) {
                synchronized (out) {
                    try {
                        out.writeByte(Wire.CURSOR);
                        out.writeFloat(x);
                        out.writeFloat(y);
                        out.writeBoolean(visible);
                        out.flush();
                    } catch (IOException ignore) {
                    }
                }
            }

            @Override
            public void mode(int mode) {
                synchronized (out) {
                    try {
                        out.writeByte(Wire.MODE);
                        out.writeInt(mode);
                        out.flush();
                    } catch (IOException ignore) {
                    }
                }
            }

            @Override
            public void learned(int code) {
                synchronized (out) {
                    try {
                        out.writeByte(Wire.LEARNED);
                        out.writeInt(code);
                        out.flush();
                    } catch (IOException ignore) {
                    }
                }
            }

            @Override
            public void log(String line) {
                synchronized (out) {
                    try {
                        out.writeByte(Wire.LOG);
                        Wire.writeString(out, line);
                        out.flush();
                    } catch (IOException ignore) {
                    }
                }
            }

            @Override
            public void devices(int mice, int keyboards) {
                synchronized (out) {
                    try {
                        out.writeByte(Wire.DEVICES);
                        out.writeInt(mice);
                        out.writeInt(keyboards);
                        out.flush();
                    } catch (IOException ignore) {
                    }
                }
            }
        };

        while (true) {
            int what = in.readUnsignedByte();
            switch (what) {
                case Wire.HELLO: {
                    in.readInt();
                    synchronized (out) {
                        out.writeByte(Wire.HELLO_OK);
                        out.writeInt(Wire.PROTOCOL);
                        Wire.writeString(out, "uid " + android.os.Process.myUid());
                        out.flush();
                    }
                    break;
                }
                case Wire.INIT: {
                    String lib = Wire.readString(in);
                    int w = in.readInt(), h = in.readInt();
                    core.init(lib, w, h, ev);
                    break;
                }
                case Wire.PROFILE:
                    core.setProfile(Wire.readString(in));
                    break;
                case Wire.SCREEN: {
                    int w = in.readInt(), h = in.readInt();
                    core.setScreen(w, h);
                    break;
                }
                case Wire.ACTIVE:
                    core.setActive(in.readBoolean());
                    break;
                case Wire.PAUSED:
                    core.setPaused(in.readBoolean());
                    break;
                case Wire.LEARN:
                    core.learn(in.readBoolean());
                    break;
                case Wire.TESTTAP: {
                    float x = in.readFloat(), y = in.readFloat();
                    core.testTap(x, y);
                    break;
                }
                case Wire.STATUS: {
                    String t = core.status();
                    synchronized (out) {
                        out.writeByte(Wire.STATUS_TEXT);
                        Wire.writeString(out, t);
                        out.flush();
                    }
                    break;
                }
                case Wire.TYPING:
                    core.setTyping(in.readBoolean());
                    break;
                case Wire.FORCESTOP:
                    core.forceStop(Wire.readString(in));
                    break;
                case Wire.SHOWTOUCH:
                    core.showTouches(in.readBoolean());
                    break;
                case Wire.PRESSKEY:
                    core.pressKey(in.readInt());
                    break;
                case Wire.LOBBY:
                    core.setLobby(in.readBoolean());
                    break;
                case Wire.ROTATION:
                    core.forceRotation(in.readInt());
                    break;
                case Wire.QUIT:
                    core.destroy();
                    return;
                default:
                    throw new IOException("unknown message " + what);
            }
        }
    }
}
