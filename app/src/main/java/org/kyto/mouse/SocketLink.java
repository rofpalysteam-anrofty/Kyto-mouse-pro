// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse;

import android.net.LocalSocket;
import android.net.LocalSocketAddress;

import org.kyto.mouse.server.Wire;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;

/** The app's end of the socket to a stand-alone server (root / adb / Shizuku legacy). */
final class SocketLink implements Link {
    private final Backend backend;
    private final LocalSocket sock;
    private final DataInputStream in;
    private final DataOutputStream out;
    private final BlockingQueue<String> statusAnswers = new ArrayBlockingQueue<String>(4);
    private volatile boolean closed;

    private SocketLink(Backend b, LocalSocket s) throws IOException {
        backend = b;
        sock = s;
        in = new DataInputStream(new BufferedInputStream(s.getInputStream()));
        out = new DataOutputStream(new BufferedOutputStream(s.getOutputStream()));
    }

    /** Returns null when no server is listening (or it is not ours). */
    static SocketLink connect(Backend b) {
        LocalSocket s = new LocalSocket();
        try {
            s.connect(new LocalSocketAddress(Wire.SOCKET, LocalSocketAddress.Namespace.ABSTRACT));
            s.setSoTimeout(3000);
            SocketLink l = new SocketLink(b, s);
            synchronized (l.out) {
                l.out.writeByte(Wire.HELLO);
                l.out.writeInt(Wire.PROTOCOL);
                l.out.flush();
            }
            if (l.in.readUnsignedByte() != Wire.HELLO_OK) throw new IOException("bad answer");
            int proto = l.in.readInt();
            String who = Wire.readString(l.in);
            if (proto != Wire.PROTOCOL) throw new IOException("server speaks protocol " + proto + " (old server: stop it and start again)");
            s.setSoTimeout(0);
            b.serverWho = who;
            l.startReader();
            return l;
        } catch (Throwable t) {
            try {
                s.close();
            } catch (IOException ignore) {
            }
            return null;
        }
    }

    private void startReader() {
        Thread t = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    while (!closed) {
                        int what = in.readUnsignedByte();
                        switch (what) {
                            case Wire.CURSOR: {
                                float x = in.readFloat(), y = in.readFloat();
                                boolean v = in.readBoolean();
                                backend.evCursor(x, y, v);
                                break;
                            }
                            case Wire.MODE:
                                backend.evMode(in.readInt());
                                break;
                            case Wire.LEARNED:
                                backend.evLearned(in.readInt());
                                break;
                            case Wire.LOG:
                                backend.evLog(Wire.readString(in));
                                break;
                            case Wire.DEVICES: {
                                int mice = in.readInt(), keys = in.readInt();
                                backend.evDevices(mice, keys);
                                break;
                            }
                            case Wire.STATUS_TEXT:
                                statusAnswers.offer(Wire.readString(in));
                                break;
                            default:
                                throw new IOException("unknown message " + what);
                        }
                    }
                } catch (Throwable e) {
                    // fall through
                }
                if (!closed) backend.linkLost(SocketLink.this);
            }
        }, "kyto-link");
        t.setDaemon(true);
        t.start();
    }

    private void send(int what, int a, int b, boolean flag, String text, float f1, float f2) {
        try {
            synchronized (out) {
                out.writeByte(what);
                switch (what) {
                    case Wire.INIT:
                        Wire.writeString(out, text);
                        out.writeInt(a);
                        out.writeInt(b);
                        break;
                    case Wire.PROFILE:
                        Wire.writeString(out, text);
                        break;
                    case Wire.SCREEN:
                        out.writeInt(a);
                        out.writeInt(b);
                        break;
                    case Wire.ROTATION:
                        out.writeInt(a);
                        break;
                    case Wire.ACTIVE:
                    case Wire.PAUSED:
                    case Wire.LEARN:
                    case Wire.TYPING:
                    case Wire.LOBBY:
                    case Wire.SHOWTOUCH:
                        out.writeBoolean(flag);
                        break;
                    case Wire.FORCESTOP:
                        Wire.writeString(out, text);
                        break;
                    case Wire.PRESSKEY:
                        out.writeInt(a);
                        break;
                    case Wire.TESTTAP:
                        out.writeFloat(f1);
                        out.writeFloat(f2);
                        break;
                    default:
                        break;
                }
                out.flush();
            }
        } catch (IOException e) {
            if (!closed) backend.linkLost(this);
        }
    }

    void init(String lib, int w, int h) {
        send(Wire.INIT, w, h, false, lib, 0, 0);
    }

    @Override
    public void setProfile(String json) {
        send(Wire.PROFILE, 0, 0, false, json, 0, 0);
    }

    @Override
    public void setScreen(int w, int h) {
        send(Wire.SCREEN, w, h, false, null, 0, 0);
    }

    @Override
    public void setActive(boolean on) {
        send(Wire.ACTIVE, 0, 0, on, null, 0, 0);
    }

    @Override
    public void setPaused(boolean paused) {
        send(Wire.PAUSED, 0, 0, paused, null, 0, 0);
    }

    @Override
    public void learn(boolean on) {
        send(Wire.LEARN, 0, 0, on, null, 0, 0);
    }

    @Override
    public void testTap(float x, float y) {
        send(Wire.TESTTAP, 0, 0, false, null, x, y);
    }

    @Override
    public void setTyping(boolean on) {
        send(Wire.TYPING, 0, 0, on, null, 0, 0);
    }

    @Override
    public void setLobby(boolean on) {
        send(Wire.LOBBY, 0, 0, on, null, 0, 0);
    }

    @Override
    public void forceRotation(int rotation) {
        send(Wire.ROTATION, rotation, 0, false, null, 0, 0);
    }

    @Override
    public void forceStop(String pkg) {
        send(Wire.FORCESTOP, 0, 0, false, pkg, 0, 0);
    }

    @Override
    public void showTouches(boolean on) {
        send(Wire.SHOWTOUCH, 0, 0, on, null, 0, 0);
    }

    @Override
    public void pressKey(int androidKey) {
        send(Wire.PRESSKEY, androidKey, 0, false, null, 0, 0);
    }

    @Override
    public String status() {
        statusAnswers.clear();
        send(Wire.STATUS, 0, 0, false, null, 0, 0);
        try {
            String s = statusAnswers.poll(3, TimeUnit.SECONDS);
            return s != null ? s : "The server did not answer.";
        } catch (InterruptedException e) {
            return "interrupted";
        }
    }

    @Override
    public void quit() {
        send(Wire.QUIT, 0, 0, false, null, 0, 0);
        close();
    }

    @Override
    public void close() {
        closed = true;
        try {
            sock.close();
        } catch (IOException ignore) {
        }
    }
}
